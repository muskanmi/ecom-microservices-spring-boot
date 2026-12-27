import { useState } from "react";
import { useNavigate, Link, Navigate } from "react-router-dom";
import { Typography } from "@mui/material";
import LoginForm from "../components/LoginForm";
import TwoFactorStep from "../components/TwoFactorStep";
import { loginUser } from "../api/authApi";
import { useAuth } from "../context/AuthContext";

const LoginPage = () => {
  const [errorMessage, setErrorMessage] = useState("");
  const [challenge, setChallenge] = useState(null);
  const navigate = useNavigate();
  const { login, user } = useAuth();

  const handleLogin = async (formData) => {
    try {
      const response = await loginUser(formData);
      if (response.data.mfaRequired || response.data.mfaSetupRequired) {
        setChallenge(response.data);
        return;
      }

      login(response.data.token);
      navigate("/dashboard");
    } catch (error) {
      const status = error.response?.status;
      let message = error.response?.data?.message;
      if (!error.response) {
        message = "Cannot reach the server. Please try again in a moment.";
      } else if (!message) {
        message =
          status === 400 || status === 401
            ? "Invalid email or password"
            : "Something went wrong on the server. Please try again.";
      }
      setErrorMessage(message);
    }
  };

  const finishLogin = (token) => {
    login(token);
    navigate("/dashboard");
  };

  if (user) {
    return <Navigate to="/dashboard" replace />;
  }

  return (
    <div className="min-h-screen flex items-center justify-center px-4">
      <div className="relative bg-paper w-full max-w-[380px] rounded pt-10 pb-8 px-8 shadow-2xl">
        <span className="absolute w-[22px] h-[22px] bg-ink rounded-full -left-[11px] top-24" />
        <span className="absolute w-[22px] h-[22px] bg-ink rounded-full -right-[11px] top-24" />

        <Typography className="!font-mono !text-[11px] !tracking-widest !uppercase !text-muted !mb-1">
          Marketplace · Admit One
        </Typography>
        <Typography className="!font-display !font-bold !text-3xl !mb-8 !leading-tight">
          {challenge ? "One more step" : "Welcome back"}
        </Typography>

        <div
          className="border-t-2 border-dashed border-black/20 absolute left-0 right-0"
          style={{ top: "107px" }}
        />

        <div className="mt-6">
          {challenge ? (
            <TwoFactorStep
              challenge={challenge}
              onSuccess={finishLogin}
              onCancel={() => setChallenge(null)}
            />
          ) : (
            <LoginForm onSubmit={handleLogin} errorMessage={errorMessage} />
          )}
        </div>

        {!challenge && (
          <p className="mt-5 text-center text-sm text-muted">
            Don't have an account?{" "}
            <Link
              to="/register"
              className="font-semibold text-ink border-b-[1.5px] border-gold no-underline"
            >
              Register here
            </Link>
          </p>
        )}
      </div>
    </div>
  );
};

export default LoginPage;
