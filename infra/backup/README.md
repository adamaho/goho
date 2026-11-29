# @goho/infra-backup

Nightly backup of the production Goho host. `src/main.ts` dumps Postgres with
`pg_dump`, then backs up the dump and the receipt uploads directory to a restic
repository in Google Drive (`My Drive/Goho Backups`) through rclone. Goho keeps
running throughout. A snapshot is tagged `goho-backup` only after restic finishes
without errors, and the job keeps the newest completed snapshot for each of the
last seven host-local dates. If the job fails, `src/alert.ts` sends you an email
through Gmail.

The backup is opt in. Deploys never install, enable or update it. Set it up once
on the host as described below.

## Host layout

| Path                                                              | Contents                                                                                     |
| ----------------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| `/opt/goho/backup`                                                | Checkout of this repository; the units run `infra/backup` from it                            |
| `/etc/goho/backup/`                                               | `production:production`, `0700`: `backup.env`, `alert.env`, `restic-password`, `rclone.conf` |
| `/var/cache/goho-backup/`                                         | `0700` work directory for the dump and run lock, created by systemd                          |
| `/etc/systemd/system/goho-backup{.service,.timer,-alert.service}` | Copies of `systemd/`                                                                         |

Every snapshot contains two paths:

- `/var/cache/goho-backup/goho.dump`: `pg_dump --format=custom` of the `goho` database
- `/var/lib/goho/receipt-uploads/`: every stored file (receipt, book and recipe images), named by file ID

Both units run as the `production` user, which owns the Goho stacks and belongs
to the `docker` group. They assume its home is `/home/production`; if
`getent passwd production` shows another, change the paths in the units.

The timer starts the job at 03:00 in the host's time zone (`timedatectl`), which
also sets the retention dates. If the host is off at 03:00, that night is
skipped; it is not run at boot.

## Set up the host

Each block below names the shell it runs in:

- **Admin:** your own account with `sudo`. It cannot read `/opt/goho` or
  `/home/production`, so admin blocks use absolute paths with `sudo`.
- **Production:** `sudo -iu production` from the admin shell. `production` has
  no `sudo`. Each production block sets its own `PATH`.

Each block starts with a `# admin` or `# production` comment. Nothing carries
over between blocks or between users.

### 1. Credential directory and mise (admin)

The units run node, restic and rclone from production's mise shims. If
`production` has no mise yet, copy the binary your own `configure-dev.sh` setup
installed instead of running another installer:

```bash
# admin
sudo install -d -o production -g production -m 0700 /etc/goho/backup
sudo test -x /home/production/.local/bin/mise || {
  sudo -u production mkdir -p /home/production/.local/bin &&
    sudo install -o production -g production -m 0755 "$HOME/.local/bin/mise" /home/production/.local/bin/mise
}
```

### 2. Tools and workspace (production)

restic must be 0.18 or newer, because the job reads `restic tag --json`, and
distro packages can be older.

```bash
# production
export PATH="$HOME/.local/share/mise/shims:$PATH"
~/.local/bin/mise use --global node@26 pnpm@12.23.0 restic@latest rclone@latest
restic version   # 0.18 or newer
id               # lists the docker group
git clone https://github.com/adamaho/goho.git /opt/goho/backup
cd /opt/goho/backup && pnpm install --frozen-lockfile --prod --filter @goho/infra-backup
```

To update later, run `git -C /opt/goho/backup pull --ff-only` and the same
`pnpm install` here, then repeat the unit install in step 7 if anything in
`systemd/` changed.

### 3. Google OAuth clients (browser)

In the [Google Cloud console](https://console.cloud.google.com), create a
project for Goho backups and enable the **Google Drive API** and **Gmail API**.

- **Consent screen:** user type External, add your own account, and add the
  scopes `https://www.googleapis.com/auth/drive.file` and
  `https://www.googleapis.com/auth/gmail.send`. Then **publish the app to In
  production**. While it is in Testing, Google expires refresh tokens after 7
  days, so backups and alerts stop working a week later. You do not need
  verification for personal use; approve the "Google hasn't verified this app"
  warning during consent.
- **rclone client:** create a Desktop app OAuth client, used only by rclone.
- **Alert client:** create a Web application OAuth client with the redirect URI
  `https://developers.google.com/oauthplayground`, used only for alerts.

Google revokes a refresh token after 6 months unused, when you remove the app's
access, or (for Gmail scopes) when you change the account password. rclone uses
its token every night. The alert token is used only when a backup fails, so send
a test alert (step 7) at least every few months.

### 4. rclone remote (production)

```bash
# production
export PATH="$HOME/.local/share/mise/shims:$PATH"
rclone config --config /etc/goho/backup/rclone.conf
chmod 600 /etc/goho/backup/rclone.conf
```

Create a new remote named `goho-backup` of type `drive`. Enter the rclone
client's ID and secret, choose scope `drive.file`, leave `root_folder_id` and
`service_account_file` blank (the root is My Drive), skip advanced config, and
answer **no** to using a web browser. Run the `rclone authorize ...` command it
prints on a computer with a browser and rclone installed, sign in as yourself,
and paste the result back. Answer no to a shared drive.

With `drive.file`, rclone can only see files it created. Do not create
`Goho Backups` in Drive yourself; `restic init` creates it in the next step.

### 5. restic repository (production)

Generate a long random password in your password manager and save the new
entry. Then write it to the host and create the repository:

```bash
# production
export PATH="$HOME/.local/share/mise/shims:$PATH"
install -m 600 /opt/goho/backup/infra/backup/.env.example /etc/goho/backup/backup.env
(umask 077; read -rsp 'restic password: ' p && printf '%s\n' "$p" > /etc/goho/backup/restic-password)
set -a; . /etc/goho/backup/backup.env; set +a
restic init
```

Keep everything a restore needs in that password manager entry: the restic
password, the Google Cloud project name, and the rclone client ID and secret.
Without the password the backups cannot be read. Only an OAuth client in the same
project can see the `drive.file` repository; if the project is lost, download
the `Goho Backups` folder from Google Drive instead and use that local copy as
the repository (`restic -r /path/to/Goho-Backups ...`).

### 6. Alert credentials (production)

Open the [OAuth Playground](https://developers.google.com/oauthplayground). In
its settings, choose **Use your own OAuth credentials** and enter the alert
client's ID and secret, keeping access type Offline. Authorize only
`https://www.googleapis.com/auth/gmail.send`, sign in as yourself, and exchange
the code for tokens. Then fill in the alert file:

```bash
# production
install -m 600 /opt/goho/backup/infra/backup/alert.env.example /etc/goho/backup/alert.env
"${EDITOR:-vi}" /etc/goho/backup/alert.env
```

It needs only the four values listed in the file: client ID, client secret,
refresh token and recipient. The alert sends only to that recipient and contains
no logs or secrets. `gmail.send` cannot read your mail, but anyone with the
client secret and refresh token can send mail as you to anyone, so protect the
file like a password. To revoke it, remove the app's access in your Google
account.

### 7. Install and verify the units (admin)

```bash
# admin
sudo install -m 0644 /opt/goho/backup/infra/backup/systemd/goho-backup{.service,.timer,-alert.service} \
  /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemd-analyze verify /etc/systemd/system/goho-backup{.service,.timer,-alert.service}
```

Send a test alert. A "Backup failed" email should arrive within a minute:

```bash
# admin
sudo systemctl start goho-backup-alert.service
sudo journalctl -u goho-backup-alert.service -n 20 --no-pager   # Sent Goho backup failure alert ...
```

Run the first backup by hand and watch it finish. It uploads every receipt photo,
so it can take hours; the unit allows 12. An interrupted run is discarded and the
next run deletes its partial upload, so let it complete. Stopping a running
backup with `systemctl stop` counts as a failure and sends an alert.

```bash
# admin
sudo systemctl start --no-block goho-backup.service
sudo journalctl -fu goho-backup.service        # ends with: Goho backup complete: snapshot=...
systemctl show -p Result goho-backup.service   # Result=success
```

Check the snapshot in a production shell:

```bash
# production
export PATH="$HOME/.local/share/mise/shims:$PATH"
set -a; . /etc/goho/backup/backup.env; set +a
restic snapshots --tag goho-backup   # one snapshot with both paths above
restic check
```

Then turn on the nightly run (admin):

```bash
# admin
sudo systemctl enable --now goho-backup.timer
systemctl list-timers goho-backup.timer   # NEXT is 03:00
```

To turn the backup off, run `sudo systemctl disable --now goho-backup.timer`.

## Restore drill

`scripts/restore-drill.sh` restores a completed snapshot into a throwaway stack
and checks it. It never touches production containers, networks, volumes or
data. Run it in a production shell, passing the server image to test with:

```bash
# production
export PATH="$HOME/.local/share/mise/shims:$PATH"
set -a; . /etc/goho/backup/backup.env; set +a
restic snapshots --tag goho-backup   # completed snapshots only
/opt/goho/backup/infra/backup/scripts/restore-drill.sh \
  "$(docker inspect --format '{{.Config.Image}}' goho-server-server-1)" # [snapshot-id]
```

Without an ID it uses the newest completed snapshot. A snapshot tagged only
`goho-backup-candidate` is from a run that did not finish; the script refuses
it, since restic ignores `--tag` for an explicit ID.

The script stops at the first error. Each wait is bounded, and on exit it
removes the restore directory, containers, network and Postgres volume it
created, by ID. It:

1. Restores the snapshot into a new private directory under `/var/tmp`.
2. Starts Postgres and the server on a new `--internal` network with no
   published ports or outside access, so pending jobs fail in the copy without
   calling OpenAI or fetching pages. The restored uploads are mounted read-only.
3. Restores the dump with `pg_restore --exit-on-error --single-transaction`;
   the server then applies any newer migrations to the copy.
4. Prints row counts, checks that every file the database references exists in
   the restored uploads, and fetches the newest receipt image through the server.

It ends with `Restore drill passed`. Check that the counts are what you expect.
The dump is taken just before the files, so a file deleted during that window
can show as missing; check whether its row was being deleted at the time.

### Replacement host

Restore only onto a host with no Goho data, in this order, and stop if any
target already has data:

1. Complete setup steps 1, 2, 4 and 5 with the existing OAuth clients, writing
   the saved restic password and skipping `restic init`.
2. Deploy only `@goho/infra-postgres`, so the `goho` database is empty.
3. Run the restore drill with the server image you will deploy.
4. Restore the snapshot again into a private directory. Load its dump into the
   empty database with the drill's `pg_restore` flags (no `--clean`), and copy
   its uploads into an empty `/var/lib/goho/receipt-uploads`. The admin creates
   that directory first with
   `sudo install -d -o production -g production -m 0700 /var/lib/goho/receipt-uploads`.
5. Deploy the server; it applies newer migrations on startup.
