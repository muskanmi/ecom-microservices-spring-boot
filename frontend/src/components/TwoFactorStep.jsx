import { useEffect, useState } from "react";
import { Alert, Button, Checkbox, FormControlLabel, TextField, Typography } from "@mui/material";
import { QRCodeSVG } from "qrcode.react";
import {
  mfaEmailSend,
  mfaSetupConfirm,
  mfaSetupStart,
  mfaVerify,
} from "../api/authApi";

const RESEND_SECONDS = 30;

const messageOf = (error, fallback) =>
  error.response?.data?.message ||
  (error.response ? fallback : "Cannot reach the server. Please try again in a moment.");

const groupSecret = (secret) => secret.replace(/(.{4})/g, "$1 ").trim();

/**
 * Second step of login/registration.
 *  - challenge.mfaSetupRequired: first time, choose and confirm a method, then save backup codes.
 *  - challenge.mfaRequired: enter a code from the authenticator app, email or a backup code.
 * Calls onSuccess(token) once a real login token is issued.
 */
export default function TwoFactorStep({ challenge, onSuccess, onCancel }) {
  const setupMode = challenge.mfaSetupRequired;
  const token = challenge.challengeToken;
  const methods = challenge.methods || [];

  const [method, setMethod] = useState(setupMode ? "" : methods[0] || "EMAIL");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [emailSent, setEmailSent] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [totp, setTotp] = useState(null); // { secret, otpauthUri }
  const [done, setDone] = useState(null); // { token, backupCodes }
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const timer = setTimeout(() => setCooldown((value) => value - 1), 1000);
    return () => clearTimeout(timer);
  }, [cooldown]);

  const choose = (next) => {
    setMethod(next);
    setCode("");
    setError("");
    setEmailSent(false);
  };

  const run = async (action) => {
    setBusy(true);
    setError("");
    try {
      await action();
    } catch (err) {
      setError(messageOf(err, "Something went wrong. Please try again."));
    } finally {
      setBusy(false);
    }
  };

  const startAuthenticator = () =>
    run(async () => {
      const response = await mfaSetupStart(token);
      setTotp(response.data);
      choose("TOTP");
    });

  const sendEmail = () =>
    run(async () => {
      await mfaEmailSend(token);
      setEmailSent(true);
      setCooldown(RESEND_SECONDS);
    });

  const chooseEmailSetup = () => {
    choose("EMAIL");
    sendEmail();
  };

  const submit = (event) => {
    event.preventDefault();
    run(async () => {
      if (setupMode) {
        const response = await mfaSetupConfirm(token, method, code.trim());
        setDone({ token: response.data.token, backupCodes: response.data.backupCodes || [] });
      } else {
        const response = await mfaVerify(token, method, code.trim());
        onSuccess(response.data.token);
      }
    });
  };

  const copyCodes = async () => {
    try {
      await navigator.clipboard.writeText(done.backupCodes.join("\n"));
    } catch {
      setError("Could not copy. Please download the codes instead.");
    }
  };

  const downloadCodes = () => {
    const blob = new Blob(
      [`Marketplace backup codes\nEach code works once.\n\n${done.backupCodes.join("\n")}\n`],
      { type: "text/plain" },
    );
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = "marketplace-backup-codes.txt";
    link.click();
    URL.revokeObjectURL(url);
  };

  const backButton = (
    <Button size="small" onClick={onCancel} sx={{ textTransform: "none", mt: 1 }}>
      ← Back to login
    </Button>
  );

  /* ---------------------- backup codes (end of setup) ---------------------- */
  if (done) {
    return (
      <div className="flex flex-col gap-3">
        <Typography className="!font-bold !text-lg">Save your backup codes</Typography>
        <Typography className="!text-sm !text-muted">
          If you lose your phone, each of these codes lets you sign in once. They are shown only
          now, so keep them somewhere safe.
        </Typography>
        <div className="grid grid-cols-2 gap-2 rounded border border-dashed border-black/30 p-3 font-mono text-sm">
          {done.backupCodes.map((item) => (
            <span key={item}>{item}</span>
          ))}
        </div>
        {error && <Alert severity="error">{error}</Alert>}
        <div className="flex gap-2">
          <Button variant="outlined" size="small" onClick={copyCodes} sx={{ textTransform: "none" }}>
            Copy
          </Button>
          <Button variant="outlined" size="small" onClick={downloadCodes} sx={{ textTransform: "none" }}>
            Download
          </Button>
        </div>
        <FormControlLabel
          control={<Checkbox checked={saved} onChange={(e) => setSaved(e.target.checked)} />}
          label="I have saved these codes"
        />
        <Button
          variant="contained"
          disabled={!saved}
          onClick={() => onSuccess(done.token)}
          sx={{ textTransform: "none" }}
        >
          Continue
        </Button>
      </div>
    );
  }

  /* ----------------------------- setup: choose ----------------------------- */
  if (setupMode && !method) {
    return (
      <div className="flex flex-col gap-3">
        <Typography className="!font-bold !text-lg">Secure your account</Typography>
        <Typography className="!text-sm !text-muted">
          Two-step verification is required. Pick how you want to get your codes.
        </Typography>
        {error && <Alert severity="error">{error}</Alert>}
        <Button variant="contained" disabled={busy} onClick={startAuthenticator} sx={{ textTransform: "none" }}>
          Authenticator app (recommended)
        </Button>
        <Button variant="outlined" disabled={busy} onClick={chooseEmailSetup} sx={{ textTransform: "none" }}>
          Email me a code
        </Button>
        {backButton}
      </div>
    );
  }

  /* ---------------------- code entry (setup and login) ---------------------- */
  const isBackup = method === "BACKUP";
  const needsEmailSend = method === "EMAIL" && !emailSent;

  return (
    <form onSubmit={submit} className="flex flex-col gap-3">
      <Typography className="!font-bold !text-lg">
        {setupMode ? "Verify your device" : "Two-step verification"}
      </Typography>

      {method === "TOTP" && setupMode && totp && (
        <>
          <Typography className="!text-sm !text-muted">
            Scan this QR code with Google Authenticator, Microsoft Authenticator or Authy, then enter
            the 6-digit code it shows.
          </Typography>
          <div className="flex justify-center rounded bg-white p-3">
            <QRCodeSVG value={totp.otpauthUri} size={168} />
          </div>
          <Typography className="!text-xs !text-muted !text-center">
            Can't scan? Enter this key manually:
            <br />
            <span className="font-mono text-ink break-all">{groupSecret(totp.secret)}</span>
          </Typography>
        </>
      )}

      {method === "TOTP" && !setupMode && (
        <Typography className="!text-sm !text-muted">
          Enter the 6-digit code from your authenticator app.
        </Typography>
      )}

      {method === "EMAIL" && (
        <Typography className="!text-sm !text-muted">
          {emailSent
            ? `We emailed a 6-digit code to ${challenge.maskedEmail}. It expires in 5 minutes.`
            : `We will email a 6-digit code to ${challenge.maskedEmail}.`}
        </Typography>
      )}

      {isBackup && (
        <Typography className="!text-sm !text-muted">
          Enter one of your saved backup codes. Each code works only once.
        </Typography>
      )}

      {error && <Alert severity="error">{error}</Alert>}

      {needsEmailSend ? (
        <Button variant="contained" disabled={busy} onClick={sendEmail} sx={{ textTransform: "none" }}>
          Send code
        </Button>
      ) : (
        <>
          <TextField
            label={isBackup ? "Backup code" : "6-digit code"}
            value={code}
            onChange={(e) => setCode(isBackup ? e.target.value.toUpperCase() : e.target.value.replace(/\D/g, "").slice(0, 6))}
            slotProps={{
              htmlInput: {
                inputMode: isBackup ? "text" : "numeric",
                autoComplete: "one-time-code",
                maxLength: isBackup ? 11 : 6,
              },
            }}
            autoFocus
            required
            fullWidth
          />
          <Button
            type="submit"
            variant="contained"
            disabled={busy || code.trim().length < (isBackup ? 10 : 6)}
            sx={{ textTransform: "none" }}
          >
            {setupMode ? "Turn on and continue" : "Verify"}
          </Button>
        </>
      )}

      {method === "EMAIL" && emailSent && (
        <Button size="small" disabled={busy || cooldown > 0} onClick={sendEmail} sx={{ textTransform: "none" }}>
          {cooldown > 0 ? `Resend code in ${cooldown}s` : "Resend code"}
        </Button>
      )}

      {!setupMode && (
        <div className="flex flex-col items-start">
          {methods.filter((item) => item !== method).map((item) => (
            <Button key={item} size="small" onClick={() => choose(item)} sx={{ textTransform: "none" }}>
              {item === "TOTP" && "Use my authenticator app"}
              {item === "EMAIL" && "Email me a code instead"}
              {item === "BACKUP" && "Use a backup code"}
            </Button>
          ))}
        </div>
      )}

      {setupMode ? (
        <Button size="small" onClick={() => { setMethod(""); setTotp(null); setError(""); }} sx={{ textTransform: "none" }}>
          ← Choose a different method
        </Button>
      ) : null}
      {backButton}
    </form>
  );
}
