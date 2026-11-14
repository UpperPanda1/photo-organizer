# Re-signing commits with your GPG key

Commits made from a cloud session are pushed **unsigned**, because your private key is not available there. GitHub shows them as "Unverified". Follow these steps on your own machine to replace them with signed versions.

> Re-signing rewrites the commits (their hashes change), so the branch must be force-pushed. Do this before anyone else builds on the branch, and before it is merged.

## 1. One-time setup

Find your key id:

```bash
gpg --list-secret-keys --keyid-format=long
```

The id is the part after the `/` on the `sec` line, e.g. `sec rsa4096/3AA5C34371567BD2`.

Tell git to use it (replace `<KEY_ID>`):

```bash
git config --global user.signingkey <KEY_ID>
```

```bash
git config --global commit.gpgsign true
```

Your git identity must match an email on the key and on your GitHub account:

```bash
git config --global user.name "Rafee-M"
```

```bash
git config --global user.email "69535896+Rafee-M@users.noreply.github.com"
```

The key's public half must be added to GitHub under **Settings → SSH and GPG keys**, and the key must list the email above as one of its identities, otherwise GitHub will still show "Unverified".

## 2. Get the branch

```bash
git fetch origin
```

```bash
git switch <branch-name>
```

```bash
git pull --ff-only
```

## 3. Re-sign

**Only the latest commit:**

```bash
git commit --amend --no-edit -S
```

**Several commits** — everything after `<base>` (for example `origin/main`, or the hash of the last commit that is already signed):

```bash
git rebase --exec 'git commit --amend --no-edit -S' <base>
```

This keeps each commit's message, author and content; only the signature (and therefore the hash) changes.

## 4. Check

```bash
git log --show-signature <base>..HEAD
```

Every commit should show `Good signature from ...`.

## 5. Push

```bash
git push --force-with-lease
```

`--force-with-lease` refuses to overwrite the branch if someone pushed to it since your last fetch.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `gpg failed to sign the data` | Run `export GPG_TTY=$(tty)` and try again; add that line to your shell profile. |
| `No secret key` | `user.signingkey` does not match a key from step 1. |
| Signed locally but GitHub says "Unverified" | The commit email is not on the key, or the public key is not on your GitHub account. |
| Push rejected after rebase | Someone else pushed; fetch, rebase onto the new tip, re-sign, push again. |

## After re-signing

If a cloud session is still working on the same branch, tell it the branch was rewritten so it fetches the new history before adding commits.
