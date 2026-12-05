import { hostname } from "node:os";

import { NodeRuntime } from "@effect/platform-node";
import {
  Clock,
  Config,
  Console,
  Duration,
  Effect,
  Option,
  Predicate,
  Redacted,
  Schedule,
  Schema,
} from "effect";
import {
  FetchHttpClient,
  HttpClient,
  HttpClientRequest,
  type HttpClientResponse,
} from "effect/http";

const tokenUrl = "https://oauth2.googleapis.com/token";
const gmailSendUrl = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";
const gmailSendScope = "https://www.googleapis.com/auth/gmail.send";
const defaultUnit = "goho-backup.service";
const requestTimeout = Duration.seconds(15);
const retrySchedule = Schedule.exponential("250 millis").pipe(
  Schedule.jittered,
  Schedule.upTo({ times: 2 }),
);

const singleTokenPattern = /^[^\s]+$/;
const printableAsciiPattern = /^[\x20-\x7e]+$/;
const safeErrorCodePattern = /^[A-Za-z0-9._:-]{1,64}$/;

class AlertError extends Schema.TaggedError<AlertError>()("GohoBackupAlert.AlertError", {
  message: Schema.String,
  retryable: Schema.Boolean,
}) {}

const TokenResponse = Schema.Struct({
  access_token: Schema.Trim.check(Schema.isNonEmpty()),
});
const decodeTokenResponse = Schema.decodeUnknownEffect(TokenResponse);

const GmailSendResponse = Schema.Struct({
  id: Schema.NonEmptyString,
});
const decodeGmailSendResponse = Schema.decodeUnknownEffect(GmailSendResponse);

const GoogleErrorResponse = Schema.Struct({
  error: Schema.optionalKey(
    Schema.Union([
      Schema.String,
      Schema.Struct({
        status: Schema.optionalKey(Schema.String),
        errors: Schema.optionalKey(
          Schema.Array(Schema.Struct({ reason: Schema.optionalKey(Schema.String) })),
        ),
      }),
    ]),
  ),
});
const decodeGoogleErrorResponse = Schema.decodeUnknownEffect(GoogleErrorResponse);

const failAlert = (message: string, retryable = false) => new AlertError({ message, retryable });

const requireNonBlank = (variable: string, value: string) => {
  const trimmed = value.trim();
  return trimmed.length > 0 && !trimmed.includes("\r") && !trimmed.includes("\n")
    ? Effect.succeed(trimmed)
    : Effect.fail(failAlert(`Backup alert configuration error: ${variable} must be nonblank.`));
};

const readRequired = (variable: string) =>
  Config.String(variable).pipe(
    Effect.mapError(() => failAlert(`Backup alert configuration error: set ${variable}.`)),
    Effect.flatMap((value) => requireNonBlank(variable, value)),
  );

const readRequiredSecret = (variable: string) =>
  Config.Redacted(variable).pipe(
    Effect.mapError(() => failAlert(`Backup alert configuration error: set ${variable}.`)),
    Effect.flatMap((value) => requireNonBlank(variable, Redacted.value(value))),
    Effect.map(Redacted.make),
  );

const readOptionalToken = (variable: string) =>
  Config.String(variable).pipe(
    Effect.option,
    Effect.map((option) => {
      if (Option.isNone(option)) return undefined;
      const trimmed = option.value.trim();
      return singleTokenPattern.test(trimmed) ? trimmed : undefined;
    }),
  );

const loadConfig = Effect.gen(function* () {
  const clientId = yield* readRequired("GOHO_BACKUP_ALERT_GMAIL_CLIENT_ID");
  const clientSecret = yield* readRequiredSecret("GOHO_BACKUP_ALERT_GMAIL_CLIENT_SECRET");
  const refreshToken = yield* readRequiredSecret("GOHO_BACKUP_ALERT_GMAIL_REFRESH_TOKEN");
  const to = yield* readRequired("GOHO_BACKUP_ALERT_TO");
  if (!singleTokenPattern.test(to) || !to.includes("@")) {
    return yield* failAlert(
      "Backup alert configuration error: GOHO_BACKUP_ALERT_TO must be a single email address.",
    );
  }
  const unit = (yield* readOptionalToken("MONITOR_UNIT")) ?? defaultUnit;
  const invocationId = yield* readOptionalToken("MONITOR_INVOCATION_ID");
  const rawHost = hostname().trim();
  const host = printableAsciiPattern.test(rawHost) ? rawHost : "unknown-host";
  return { clientId, clientSecret, refreshToken, to, unit, host, invocationId };
});

const buildRawEmail = (
  input: {
    readonly to: string;
    readonly unit: string;
    readonly host: string;
    readonly invocationId: string | undefined;
  },
  timestamp: Date,
): string => {
  const headers = [
    `To: ${input.to}`,
    `Subject: [Goho] Backup failed on ${input.host} (${input.unit})`,
    `Date: ${timestamp.toUTCString().replace(/ GMT$/, " +0000")}`,
    "MIME-Version: 1.0",
    "Content-Type: text/plain; charset=utf-8",
    "Content-Transfer-Encoding: 8bit",
    "Auto-Submitted: auto-generated",
  ];

  const bodyLines = [
    "The scheduled Goho backup failed.",
    "",
    `Host: ${input.host}`,
    `Unit: ${input.unit}`,
    `Time (UTC): ${timestamp.toISOString()}`,
    ...(input.invocationId === undefined ? [] : [`Invocation: ${input.invocationId}`]),
    "",
    "Backup logs and secrets are intentionally omitted from this email.",
    "Inspect the local backup journal on the host for details:",
    `  journalctl -u ${input.unit} -n 100 --no-pager`,
    ...(input.invocationId === undefined
      ? []
      : [`  journalctl _SYSTEMD_INVOCATION_ID=${input.invocationId} --no-pager`]),
  ];

  return Buffer.from(
    `${headers.join("\r\n")}\r\n\r\n${bodyLines.join("\r\n")}\r\n`,
    "utf8",
  ).toString("base64url");
};

const readSafeErrorCode = (response: HttpClientResponse.HttpClientResponse) =>
  response.json.pipe(
    Effect.flatMap(decodeGoogleErrorResponse),
    Effect.map(({ error }) => {
      const code = Predicate.isString(error)
        ? error
        : (error?.errors?.[0]?.reason ?? error?.status);
      return code !== undefined && safeErrorCodePattern.test(code) ? code : undefined;
    }),
    Effect.option,
    Effect.map((option) => Option.getOrUndefined(option)),
  );

const formatFailure = (
  label: string,
  reason: string,
  hint: string,
  status?: number,
  code?: string,
): string => {
  const details = [reason];
  if (status !== undefined) details.push(`status=${status}`);
  if (code !== undefined) details.push(`code=${code}`);
  return `Backup alert ${label} failed (${details.join(", ")}): ${hint}.`;
};

const configureClient = (client: HttpClient.HttpClient) =>
  client.pipe(
    HttpClient.withScope,
    // Keep internal tracing headers off Google requests and refuse redirects so
    // credentials and bearer tokens are never resent elsewhere.
    HttpClient.transform((effect) =>
      effect.pipe(
        Effect.provideService(HttpClient.TracerPropagationEnabled, false),
        Effect.provideService(FetchHttpClient.RequestInit, { redirect: "error" }),
      ),
    ),
  );

const postJson = <A>(
  client: ReturnType<typeof configureClient>,
  options: {
    readonly label: string;
    readonly request: HttpClientRequest.HttpClientRequest;
    readonly decode: (body: unknown) => Effect.Effect<A, Schema.SchemaError>;
    readonly retryTransport: boolean;
    readonly hint: (code: string | undefined) => string;
  },
) => {
  const attempt = Effect.scoped(
    Effect.gen(function* () {
      const response = yield* client
        .execute(options.request)
        .pipe(
          Effect.mapError(() =>
            failAlert(
              formatFailure(options.label, "transport", options.hint(undefined)),
              options.retryTransport,
            ),
          ),
        );
      if (response.status < 200 || response.status > 299) {
        const code = yield* readSafeErrorCode(response);
        const retryable =
          response.status === 429 ||
          response.status >= 500 ||
          (options.retryTransport && response.status === 408);
        return yield* failAlert(
          formatFailure(options.label, "status", options.hint(code), response.status, code),
          retryable,
        );
      }
      return yield* response.json.pipe(
        Effect.flatMap(options.decode),
        Effect.mapError(() =>
          failAlert(
            formatFailure(
              options.label,
              "invalid_response",
              options.hint(undefined),
              response.status,
            ),
          ),
        ),
      );
    }),
  ).pipe(
    Effect.timeoutOrElse({
      duration: requestTimeout,
      orElse: () =>
        Effect.fail(
          failAlert(
            formatFailure(options.label, "timeout", options.hint(undefined)),
            options.retryTransport,
          ),
        ),
    }),
  );

  return attempt.pipe(
    Effect.retry({
      schedule: retrySchedule,
      while: (error) => error.retryable,
    }),
  );
};

const main = Effect.gen(function* () {
  const config = yield* loadConfig;
  const nowMillis = yield* Clock.currentTimeMillis;
  const rawMessage = buildRawEmail(config, new Date(nowMillis));

  const client = configureClient(yield* HttpClient.HttpClient);

  const token = yield* postJson(client, {
    label: "Google OAuth token exchange",
    request: HttpClientRequest.post(tokenUrl).pipe(
      HttpClientRequest.acceptJson,
      HttpClientRequest.bodyUrlParams({
        client_id: config.clientId,
        client_secret: Redacted.value(config.clientSecret),
        refresh_token: Redacted.value(config.refreshToken),
        grant_type: "refresh_token",
      }),
    ),
    decode: decodeTokenResponse,
    retryTransport: true,
    hint: (code) =>
      code === "invalid_grant"
        ? "re-run Gmail OAuth consent to issue a new refresh token"
        : "verify Gmail OAuth credentials and network connectivity",
  });

  const sendRequest = yield* HttpClientRequest.post(gmailSendUrl).pipe(
    HttpClientRequest.acceptJson,
    HttpClientRequest.bearerToken(Redacted.make(token.access_token)),
    HttpClientRequest.bodyJson({ raw: rawMessage }),
    Effect.orDie,
  );

  const sent = yield* postJson(client, {
    label: "Gmail API send",
    request: sendRequest,
    decode: decodeGmailSendResponse,
    retryTransport: false,
    hint: () => `verify ${gmailSendScope} scope, recipient address, and network connectivity`,
  });

  yield* Console.log(
    `Sent Goho backup failure alert for ${config.unit} on ${config.host} (messageId=${sent.id}).`,
  );
});

main.pipe(
  Effect.tapError((error) => Console.error(error.message)),
  Effect.tapDefect(() => Console.error("Backup alert failed unexpectedly.")),
  Effect.provide(FetchHttpClient.layer),
  NodeRuntime.runMain({ disableErrorReporting: true }),
);
