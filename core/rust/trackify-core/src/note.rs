//! `NoteBlocks`. Mirrors `core/domain` `NoteBlock`, `NoteBlocks`, `MAX_PHOTOS_PER_NOTE`.
use serde::{Deserialize, Serialize};

pub const MAX_PHOTOS_PER_NOTE: usize = 5;

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum NoteType { Heading, Bullet, Task, Paragraph }

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct NoteBlock {
    pub kind: NoteType,
    pub text: String,
    pub checked: bool,
    pub order: i32,
}

pub fn parse(content: &str) -> Vec<NoteBlock> {
    let mut out = Vec::new();
    for (i, raw) in content.lines().enumerate() {
        let line = raw.trim_end();
        if line.trim().is_empty() { continue; }
        let (kind, text, checked) = if let Some(rest) = line.strip_prefix("# ") {
            (NoteType::Heading, rest.to_string(), false)
        } else if let Some(rest) = line.strip_prefix("- [x] ").or_else(|| line.strip_prefix("- [X] ")) {
            (NoteType::Task, rest.to_string(), true)
        } else if let Some(rest) = line.strip_prefix("- [ ] ") {
            (NoteType::Task, rest.to_string(), false)
        } else if let Some(rest) = line.strip_prefix("- ").or_else(|| line.strip_prefix("* ")) {
            (NoteType::Bullet, rest.to_string(), false)
        } else {
            (NoteType::Paragraph, line.to_string(), false)
        };
        out.push(NoteBlock { kind, text, checked, order: i as i32 });
    }
    if out.is_empty() { out.push(NoteBlock { kind: NoteType::Paragraph, text: String::new(), checked: false, order: 0 }); }
    out
}

pub fn serialize(blocks: &[NoteBlock]) -> String {
    blocks.iter().filter(|b| !b.text.trim().is_empty() || b.kind == NoteType::Task).map(|b| match b.kind {
        NoteType::Heading => format!("# {}", b.text),
        NoteType::Bullet => format!("- {}", b.text),
        NoteType::Task => format!("- [{}] {}", if b.checked { "x" } else { " " }, b.text),
        NoteType::Paragraph => b.text.clone(),
    }).collect::<Vec<_>>().join("\n")
}

pub fn task_progress(blocks: &[NoteBlock]) -> (usize, usize, f32) {
    let tasks: Vec<&NoteBlock> = blocks.iter().filter(|b| b.kind == NoteType::Task).collect();
    if tasks.is_empty() { return (0, 0, 0.0); }
    let completed = tasks.iter().filter(|b| b.checked).count();
    let total = tasks.len();
    let pct = (completed as f32 / total as f32) * 100.0;
    (completed, total, pct)
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn round_trip() {
        let s = "# Title\n- item\n- [x] done\n- [ ] todo\npara";
        let blocks = parse(s);
        assert!(blocks.iter().any(|b| b.kind == NoteType::Heading));
        assert!(blocks.iter().any(|b| b.kind == NoteType::Task && b.checked));
        assert_eq!(serialize(&blocks).contains("- [x] done"), true);
    }
}
