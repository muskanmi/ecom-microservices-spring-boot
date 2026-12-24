import { useEffect, useRef, useState } from "react";
import {
  Box,
  Button,
  Chip,
  CircularProgress,
  IconButton,
  InputBase,
  Paper,
  Typography,
} from "@mui/material";
import { Close, DeleteSweepOutlined, SmartToyOutlined, Send } from "@mui/icons-material";

import {
  answerSupportAction,
  clearSupportHistory,
  loadSupportHistory,
  sendSupportMessage,
} from "../api/supportApi";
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

const BUTTON_SIZE = 76;
const POSITION_KEY = "supportChatPosition";

const clampPosition = (x, y) => ({
  x: Math.min(Math.max(8, x), window.innerWidth - BUTTON_SIZE - 8),
  y: Math.min(Math.max(8, y), window.innerHeight - BUTTON_SIZE - 8),
});

const loadPosition = () => {
  try {
    const saved = JSON.parse(localStorage.getItem(POSITION_KEY));

    if (saved && Number.isFinite(saved.x) && Number.isFinite(saved.y)) {
      return clampPosition(saved.x, saved.y);
    }
  } catch {
    // ignore unreadable saved position
  }

  return clampPosition(window.innerWidth, window.innerHeight);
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
  const [answered, setAnswered] = useState({}); // action id -> "working" | "done"
  const endRef = useRef(null);
  const [position, setPosition] = useState(loadPosition);
  const [dragging, setDragging] = useState(false);
  const drag = useRef(null);
  const historyLoaded = useRef(false);

  // Keep the button on screen when the window is resized.
  useEffect(() => {
    const onResize = () => setPosition((current) => clampPosition(current.x, current.y));

    window.addEventListener("resize", onResize);
    return () => window.removeEventListener("resize", onResize);
  }, []);

  // Other pages (e.g. Help & Support) can open the assistant, optionally with
  // a question already typed in: window.dispatchEvent(new CustomEvent("open-support-chat", { detail: { prefill } }))
  useEffect(() => {
    const onOpen = (event) => {
      setOpen(true);
      if (event.detail?.prefill) setInput(event.detail.prefill);
    };

    window.addEventListener("open-support-chat", onOpen);
    return () => window.removeEventListener("open-support-chat", onOpen);
  }, []);

  const onPointerDown = (event) => {
    event.currentTarget.setPointerCapture(event.pointerId);
    drag.current = {
      startX: event.clientX,
      startY: event.clientY,
      originX: position.x,
      originY: position.y,
      moved: false,
    };
  };

  const onPointerMove = (event) => {
    const state = drag.current;

    if (!state) {
      return;
    }

    const dx = event.clientX - state.startX;
    const dy = event.clientY - state.startY;

    if (!state.moved && Math.hypot(dx, dy) < 6) {
      return;
    }

    state.moved = true;
    setDragging(true);
    setPosition(clampPosition(state.originX + dx, state.originY + dy));
  };

  const onPointerUp = () => {
    const state = drag.current;

    drag.current = null;
    setDragging(false);

    if (!state) {
      return;
    }

    if (state.moved) {
      try {
        localStorage.setItem(POSITION_KEY, JSON.stringify(position));
      } catch {
        // storage can be unavailable; the position just will not be remembered
      }
    } else {
      setOpen((value) => !value);
    }
  };

  // The chat window opens next to the button, on whichever side has room.
  const panelWidth = Math.min(380, window.innerWidth - 16);
  const panelHeight = Math.min(520, Math.round(window.innerHeight * 0.7));
  const fitsAbove = position.y - panelHeight - 12 >= 8;
  const fitsBelow = position.y + BUTTON_SIZE + 12 + panelHeight <= window.innerHeight - 8;
  const centeredLeft = Math.min(
    Math.max(8, position.x + BUTTON_SIZE - panelWidth),
    window.innerWidth - panelWidth - 8,
  );

  let panelLeft = centeredLeft;
  let panelTop;

  if (fitsAbove && (position.y > window.innerHeight / 2 || !fitsBelow)) {
    panelTop = position.y - panelHeight - 12;
  } else if (fitsBelow) {
    panelTop = position.y + BUTTON_SIZE + 12;
  } else {
    // No room above or below: put the window beside the button.
    panelTop = Math.min(Math.max(8, position.y), window.innerHeight - panelHeight - 8);
    panelLeft =
      position.x - panelWidth - 12 >= 8
        ? position.x - panelWidth - 12
        : Math.min(position.x + BUTTON_SIZE + 12, window.innerWidth - panelWidth - 8);
  }

  // Restore the saved conversation the first time the chat is opened.
  useEffect(() => {
    if (!open || !token || historyLoaded.current) {
      return;
    }

    historyLoaded.current = true;

    loadSupportHistory(token)
      .then((response) => {
        const saved = response.data.map((m) => ({
          role: m.role === "USER" ? "user" : "assistant",
          text: m.text,
        }));

        if (saved.length > 0) {
          setMessages((current) => [WELCOME, ...saved, ...current.slice(1)]);
        }
      })
      .catch(() => {
        // Without history the chat simply starts fresh.
      });
  }, [open, token]);

  const clearChat = async () => {
    try {
      await clearSupportHistory(token);
      setMessages([WELCOME]);
    } catch {
      setMessages((current) => [
        ...current,
        { role: "assistant", text: "Sorry, I could not clear the chat. Please try again.", error: true },
      ]);
    }
  };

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
        {
          role: "assistant",
          text: response.data.response,
          actions: response.data.actions || [],
        },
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

  const answerAction = async (action, decision) => {
    setAnswered((current) => ({ ...current, [action.id]: "working" }));

    try {
      const response = await answerSupportAction(action.id, decision, token);

      setMessages((current) => [
        ...current,
        { role: "assistant", text: response.data.response },
      ]);
    } catch (err) {
      setMessages((current) => [
        ...current,
        {
          role: "assistant",
          text: err.response?.data?.message || "Sorry, that did not work. Please try again.",
          error: true,
        },
      ]);
    } finally {
      setAnswered((current) => ({ ...current, [action.id]: "done" }));
    }
  };

  return (
    <>
      {open && (
        <Paper
          elevation={8}
          sx={{
            position: "fixed",
            left: panelLeft,
            top: panelTop,
            width: panelWidth,
            height: panelHeight,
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
              aria-label="Clear chat"
              title="Clear chat"
              onClick={clearChat}
              sx={{ color: "inherit" }}
            >
              <DeleteSweepOutlined fontSize="small" />
            </IconButton>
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

                {(m.actions || []).map((action) => (
                  <Box
                    key={action.id}
                    sx={{
                      mt: 1.25,
                      p: 1.5,
                      border: 1,
                      borderColor: "divider",
                      borderRadius: 2,
                      bgcolor: "action.hover",
                    }}
                  >
                    <Typography variant="subtitle2" sx={{ fontWeight: 700 }}>
                      {action.title}
                    </Typography>
                    <Typography variant="body2" sx={{ color: "text.secondary", mb: 1 }}>
                      {action.description}
                    </Typography>
                    <Box sx={{ display: "flex", gap: 1 }}>
                      <Button
                        size="small"
                        variant="contained"
                        color="error"
                        disabled={Boolean(answered[action.id])}
                        onClick={() => answerAction(action, "confirm")}
                      >
                        {answered[action.id] === "working" ? "Working..." : action.confirmLabel}
                      </Button>
                      <Button
                        size="small"
                        variant="outlined"
                        disabled={Boolean(answered[action.id])}
                        onClick={() => answerAction(action, "decline")}
                      >
                        No, keep it
                      </Button>
                    </Box>
                  </Box>
                ))}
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

      <Box
        role="button"
        tabIndex={0}
        aria-label={open ? "Close support chat" : "Open support chat (drag to move)"}
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerUp}
        onPointerCancel={onPointerUp}
        onKeyDown={(event) => {
          if (event.key === "Enter" || event.key === " ") {
            event.preventDefault();
            setOpen((value) => !value);
          }
        }}
        sx={{
          position: "fixed",
          left: position.x,
          top: position.y,
          width: BUTTON_SIZE,
          height: BUTTON_SIZE,
          borderRadius: "50%",
          display: "grid",
          placeItems: "center",
          bgcolor: "primary.main",
          color: "primary.contrastText",
          boxShadow: dragging ? 12 : 6,
          cursor: dragging ? "grabbing" : "grab",
          touchAction: "none",
          userSelect: "none",
          zIndex: 1300,
          transform: dragging ? "scale(1.08)" : "scale(1)",
          transition: dragging ? "none" : "transform 0.15s, box-shadow 0.15s",
          "&:focus-visible": { outline: "3px solid", outlineColor: "primary.dark" },
        }}
      >
        {open ? <Close sx={{ fontSize: 38 }} /> : <SmartToyOutlined sx={{ fontSize: 42 }} />}
      </Box>
    </>
  );
};

export default SupportChat;
