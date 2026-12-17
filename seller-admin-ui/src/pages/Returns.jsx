import { useCallback, useEffect, useState } from "react";

import { decideReturn, getReturns } from "../services/orderApi";

const STATUS_STYLE = {
  REQUESTED: "bg-amber-100 text-amber-800",
  REFUNDED: "bg-green-100 text-green-800",
  REJECTED: "bg-red-100 text-red-700",
};

const STATUS_LABEL = {
  REQUESTED: "Needs decision",
  REFUNDED: "Approved, refunded",
  REJECTED: "Rejected",
};

function formatDate(value) {
  return value
    ? new Date(value).toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
      })
    : "—";
}

function Returns() {
  const [returns, setReturns] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notes, setNotes] = useState({});
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      const response = await getReturns();
      setReturns(response.data);
      setError("");
    } catch (e) {
      setError(e.userMessage || "Could not load return requests.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    load();
  }, [load]);

  const decide = async (item, approve) => {
    if (
      approve &&
      !window.confirm(
        `Approve this return? The customer's payment for order #${item.orderId} will be refunded.`,
      )
    ) {
      return;
    }
    setBusyId(item.id);
    try {
      await decideReturn(item.id, approve, notes[item.id] || "");
      await load();
    } catch (e) {
      setError(
        e.response?.data?.message || e.userMessage || "Could not save your decision.",
      );
    } finally {
      setBusyId(null);
    }
  };

  const pending = returns.filter((r) => r.status === "REQUESTED").length;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-[#173F3D]">Returns</h1>
        <p className="text-sm text-[#756F64]">
          {pending > 0
            ? `${pending} request${pending > 1 ? "s" : ""} waiting for your decision.`
            : "No requests waiting for a decision."}
        </p>
      </div>

      {error && (
        <div className="rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
      )}

      {loading && <p className="text-sm text-[#756F64]">Loading...</p>}

      {!loading && returns.length === 0 && (
        <div className="rounded-lg border border-[#E7DDCC] bg-white p-8 text-center text-sm text-[#756F64]">
          Customers have not requested any returns yet.
        </div>
      )}

      <div className="space-y-4">
        {returns.map((item) => (
          <div
            key={item.id}
            className="rounded-lg border border-[#E7DDCC] bg-white p-5"
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="font-semibold text-[#173F3D]">
                Order #{item.orderId}
                <span className="ml-2 text-xs font-normal text-[#756F64]">
                  requested {formatDate(item.createdAt)}
                </span>
              </div>
              <span
                className={`rounded-full px-3 py-1 text-xs font-semibold ${STATUS_STYLE[item.status] || ""}`}
              >
                {STATUS_LABEL[item.status] || item.status}
              </span>
            </div>

            <p className="mt-3 text-sm">
              <span className="font-semibold">Reason:</span> {item.reason}
            </p>
            {item.details && (
              <p className="mt-1 text-sm text-[#4B463D]">{item.details}</p>
            )}
            {item.decisionNote && (
              <p className="mt-1 text-sm text-[#756F64]">
                Your note: {item.decisionNote}
              </p>
            )}

            {item.status === "REQUESTED" && (
              <div className="mt-4 space-y-3">
                <input
                  type="text"
                  maxLength={500}
                  placeholder="Note for the customer (optional)"
                  value={notes[item.id] || ""}
                  onChange={(e) =>
                    setNotes((prev) => ({ ...prev, [item.id]: e.target.value }))
                  }
                  className="w-full rounded-md border border-[#E7DDCC] px-3 py-2 text-sm"
                />
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={busyId === item.id}
                    onClick={() => decide(item, true)}
                    className="rounded-md bg-[#173F3D] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
                  >
                    Approve and refund
                  </button>
                  <button
                    type="button"
                    disabled={busyId === item.id}
                    onClick={() => decide(item, false)}
                    className="rounded-md border border-red-300 px-4 py-2 text-sm font-semibold text-red-700 disabled:opacity-50"
                  >
                    Reject
                  </button>
                </div>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

export default Returns;
