const PROFILE_URL = "https://buymeacoffee.com/jayveer.kumar";

/**
 * "Buy me a coffee" card. Show it right under the download button once the converted song is ready,
 * because that is the moment the user is happiest with the result.
 */
export default function BuyMeCoffee({
  href = PROFILE_URL,
  title = "Loved your song?",
  text = "HoloSound is free. If it made your music sound magical, you can support it with a coffee.",
}) {
  return (
    <div
      style={{
        marginTop: "20px",
        padding: "16px 18px",
        borderRadius: "14px",
        border: "1px solid rgba(255, 221, 0, 0.35)",
        background: "rgba(255, 221, 0, 0.08)",
        display: "flex",
        flexWrap: "wrap",
        alignItems: "center",
        justifyContent: "space-between",
        gap: "12px",
        textAlign: "left",
      }}
    >
      <div style={{ flex: "1 1 220px", minWidth: 0 }}>
        <div style={{ fontWeight: 700, fontSize: "1rem" }}>{title}</div>
        <div style={{ fontSize: "0.875rem", opacity: 0.8, marginTop: "2px" }}>{text}</div>
      </div>

      <a
        href={href}
        target="_blank"
        rel="noopener noreferrer"
        aria-label="Buy me a coffee (opens in a new tab)"
        style={{
          display: "inline-flex",
          alignItems: "center",
          gap: "8px",
          padding: "10px 18px",
          borderRadius: "999px",
          background: "#FFDD00",
          color: "#000",
          fontWeight: 700,
          fontSize: "0.95rem",
          textDecoration: "none",
          whiteSpace: "nowrap",
          boxShadow: "0 2px 10px rgba(255, 221, 0, 0.25)",
        }}
      >
        <span aria-hidden="true" style={{ fontSize: "1.15rem" }}>☕</span>
        Buy me a coffee
      </a>
    </div>
  );
}