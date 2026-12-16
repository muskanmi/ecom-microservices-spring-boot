import { useEffect, useRef, useState } from "react";
import {
  Box,
  Chip,
  CircularProgress,
  Fab,
  IconButton,
  InputBase,
  Paper,
  Typography,
} from "@mui/material";
import { Close, SmartToyOutlined, Send } from "@mui/icons-material";

import { sendSupportMessage } from "../api/supportApi";
import { useAuth } from "../context/AuthContext";

const SUGGESTIONS = [
  "Where is my order?",
  "How do I return a product?",
  "I want a refund",
];

const WELCOME = {
  role: "assistant",
  text: "Hi! I'm the SmartCart assistant. Ask me about orders, returns, refunds or payments.",
};

/** Shows **bold** text from the assistant as bold instead of literal asterisks. */
const renderText = (text) =>
  text.split(/(\*\*[^*]+\*\*)/g).map((part, index) =>
    part.startsWith("**") && part.endsWith("**") && part.length > 4 ? (
      <strong key={index}>{part.slice(2, -2)}</strong>
    ) : (
      part
    ),
  );

/** Floating AI support chat for signed-in customers. */
const SupportChat = () => {
  const { token } = useAuth();
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState([WELCOME]);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false);
  const endRef = useRef(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, sending, open]);

  if (!token) {
    return null;
  }

  const send = async (text) => {
    const message = text.trim();

    if (!message || sending) {
      return;
    }

    setMessages((current) => [...current, { role: "user", text: message }]);
    setInput("");
    setSending(true);

    try {
      const response = await sendSupportMessage(message, token);
      setMessages((current) => [
        ...current,
        { role: "assistant", text: response.data.response },
      ]);
    } catch (err) {
      const status = err.response?.status;
      const text =
        status === 503
          ? "The assistant is unavailable right now. Please try again in a moment."
          : status === 401
            ? "Please sign in again to chat with support."
            : "Sorry, I could not reach support. Please try again.";

      setMessages((current) => [
        ...current,
        { role: "assistant", text, error: true },
      ]);
    } finally {
      setSending(false);
    }
  };

  return (
    <>
      {open && (
        <Paper
          elevation={8}
          sx={{
            position: "fixed",
            right: { xs: 8, sm: 24 },
            bottom: { xs: 80, sm: 96 },
            width: { xs: "calc(100vw - 16px)", sm: 380 },
            height: { xs: "70vh", sm: 520 },
            display: "flex",
            flexDirection: "column",
            borderRadius: 3,
            overflow: "hidden",
            zIndex: 1300,
          }}
        >
          <Box
            sx={{
              px: 2,
              py: 1.5,
              display: "flex",
              alignItems: "center",
              gap: 1,
              bgcolor: "primary.main",
              color: "primary.contrastText",
            }}
          >
            <SmartToyOutlined />
            <Box sx={{ flex: 1 }}>
              <Typography sx={{ fontWeight: 700, lineHeight: 1.2 }}>
                SmartCart Support
              </Typography>
              <Typography variant="caption" sx={{ opacity: 0.85 }}>
                AI assistant
              </Typography>
            </Box>
            <IconButton
              size="small"
              aria-label="Close chat"
              onClick={() => setOpen(false)}
              sx={{ color: "inherit" }}
            >
              <Close fontSize="small" />
            </IconButton>
          </Box>

          <Box
            sx={{
              flex: 1,
              overflowY: "auto",
              p: 2,
              display: "flex",
              flexDirection: "column",
              gap: 1.25,
              bgcolor: "action.hover",
            }}
          >
            {messages.map((m, index) => (
              <Box
                key={index}
                sx={{
                  alignSelf: m.role === "user" ? "flex-end" : "flex-start",
                  maxWidth: "85%",
                  px: 1.75,
                  py: 1,
                  borderRadius: 2.5,
                  whiteSpace: "pre-wrap",
                  wordBreak: "break-word",
                  bgcolor:
                    m.role === "user"
                      ? "primary.main"
                      : m.error
                        ? "error.light"
                        : "background.paper",
                  color:
                    m.role === "user" ? "primary.contrastText" : "text.primary",
                  boxShadow: m.role === "user" ? 0 : 1,
                }}
              >
                <Typography variant="body2">{renderText(m.text)}</Typography>
              </Box>
            ))}

            {messages.length === 1 && (
              <Box sx={{ display: "flex", flexWrap: "wrap", gap: 1 }}>
                {SUGGESTIONS.map((suggestion) => (
                  <Chip
                    key={suggestion}
                    label={suggestion}
                    size="small"
                    clickable
                    variant="outlined"
                    onClick={() => send(suggestion)}
                  />
                ))}
              </Box>
            )}

            {sending && (
              <Box
                sx={{
                  alignSelf: "flex-start",
                  display: "flex",
                  alignItems: "center",
                  gap: 1,
                  px: 1.75,
                  py: 1,
                  borderRadius: 2.5,
                  bgcolor: "background.paper",
                  boxShadow: 1,
                }}
              >
                <CircularProgress size={14} />
                <Typography variant="body2" sx={{ color: "text.secondary" }}>
                  Typing...
                </Typography>
              </Box>
            )}
            <div ref={endRef} />
          </Box>

          <Box
            component="form"
            onSubmit={(event) => {
              event.preventDefault();
              send(input);
            }}
            sx={{
              display: "flex",
              alignItems: "center",
              gap: 1,
              px: 1.5,
              py: 1,
              borderTop: 1,
              borderColor: "divider",
            }}
          >
            <InputBase
              fullWidth
              placeholder="Type your question..."
              value={input}
              onChange={(event) => setInput(event.target.value)}
              disabled={sending}
              inputProps={{ maxLength: 2000, "aria-label": "Message" }}
            />
            <IconButton
              type="submit"
              color="primary"
              aria-label="Send message"
              disabled={sending || !input.trim()}
            >
              <Send />
            </IconButton>
          </Box>
        </Paper>
      )}

      <Fab
        color="primary"
        aria-label={open ? "Close support chat" : "Open support chat"}
        onClick={() => setOpen((value) => !value)}
        sx={{
          position: "fixed",
          right: { xs: 16, sm: 24 },
          bottom: { xs: 16, sm: 24 },
          zIndex: 1300,
        }}
      >
        {open ? <Close /> : <SmartToyOutlined />}
      </Fab>
    </>
  );
};

export default SupportChat;
