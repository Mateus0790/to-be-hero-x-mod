//! Chat text as vanilla text components: a translation key (so `en_us.json` and `pt_br.json`
//! translate it on every client) with an English fallback for clients without the mod's
//! language files.

/// A translatable message with `%s` arguments.
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Msg {
    /// The translation key, as in `assets/tobeherox/lang/*.json`.
    pub key: &'static str,
    /// The English text shown when the key is missing.
    pub fallback: &'static str,
    /// The `%s` arguments, in order.
    pub args: Vec<String>,
    /// A vanilla color name, or none.
    pub color: Option<&'static str>,
}

impl Msg {
    /// A message with its key and English fallback.
    pub fn new(key: &'static str, fallback: &'static str) -> Self {
        Self {
            key,
            fallback,
            args: Vec::new(),
            color: None,
        }
    }

    /// Adds the next `%s` argument.
    pub fn arg(mut self, value: impl Into<String>) -> Self {
        self.args.push(value.into());
        self
    }

    /// Colors the message.
    pub fn color(mut self, color: &'static str) -> Self {
        self.color = Some(color);
        self
    }

    /// The fallback with its arguments filled in (for logs and tests).
    pub fn plain(&self) -> String {
        let mut out = String::new();
        let mut args = self.args.iter();
        let mut rest = self.fallback;
        while let Some(i) = rest.find("%s") {
            out.push_str(&rest[..i]);
            out.push_str(args.next().map(String::as_str).unwrap_or(""));
            rest = &rest[i + 2..];
        }
        out.push_str(rest);
        out
    }

    /// The text component as JSON, which also reads as SNBT on 26.3.
    pub fn to_json(&self) -> String {
        let mut s = format!(
            "{{\"translate\":\"{}\",\"fallback\":\"{}\"",
            json_escape(self.key),
            json_escape(self.fallback)
        );
        if !self.args.is_empty() {
            s.push_str(",\"with\":[");
            for (i, a) in self.args.iter().enumerate() {
                if i > 0 {
                    s.push(',');
                }
                s.push('"');
                s.push_str(&json_escape(a));
                s.push('"');
            }
            s.push(']');
        }
        if let Some(c) = self.color {
            s.push_str(",\"color\":\"");
            s.push_str(c);
            s.push('"');
        }
        s.push('}');
        s
    }

    /// `tellraw <target> <component>`.
    pub fn tellraw(&self, target: &str) -> String {
        format!("tellraw {target} {}", self.to_json())
    }

    /// `title <target> actionbar <component>`: the line above the hotbar.
    pub fn title_actionbar(&self, target: &str) -> String {
        format!("title {target} actionbar {}", self.to_json())
    }
}

/// Escapes a string for a JSON string literal.
pub fn json_escape(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        match ch {
            '"' => out.push_str("\\\""),
            '\\' => out.push_str("\\\\"),
            '\n' => out.push_str("\\n"),
            '\r' => out.push_str("\\r"),
            '\t' => out.push_str("\\t"),
            c if (c as u32) < 0x20 => out.push_str(&format!("\\u{:04x}", c as u32)),
            c => out.push(c),
        }
    }
    out
}
