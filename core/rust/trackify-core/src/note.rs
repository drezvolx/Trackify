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
    if content.trim().is_empty() { return Vec::new(); }
    let mut out = Vec::new();
    for (i, raw) in content.lines().enumerate() {
        let line = raw.trim_end_matches('\r');
        let (kind, text, checked) = if let Some(rest) = line.strip_prefix("# ") {
            (NoteType::Heading, rest.to_string(), false)
        } else if let Some(rest) = line.strip_prefix("- ") {
            (NoteType::Bullet, rest.to_string(), false)
        } else if let Some(rest) = strip_task_checked(line) {
            (NoteType::Task, rest.to_string(), true)
        } else if let Some(rest) = line.strip_prefix("[ ] ") {
            (NoteType::Task, rest.to_string(), false)
        } else {
            (NoteType::Paragraph, line.to_string(), false)
        };
        out.push(NoteBlock { kind, text, checked, order: i as i32 });
    }
    out
}

fn strip_task_checked(line: &str) -> Option<&str> {
    if let Some(rest) = line.strip_prefix("[x] ") { return Some(rest); }
    if let Some(rest) = line.strip_prefix("[X] ") { return Some(rest); }
    None
}

pub fn serialize(blocks: &[NoteBlock]) -> String {
    blocks.iter().map(|b| match b.kind {
        NoteType::Heading => format!("# {}", b.text),
        NoteType::Bullet => format!("- {}", b.text),
        NoteType::Task => format!("[{}] {}", if b.checked { "x" } else { " " }, b.text),
        NoteType::Paragraph => b.text.clone(),
    }).collect::<Vec<_>>().join("\n").trim_end().to_string()
}

pub fn task_progress(blocks: &[NoteBlock]) -> (usize, usize, f32) {
    let tasks: Vec<&NoteBlock> = blocks.iter().filter(|b| b.kind == NoteType::Task).collect();
    if tasks.is_empty() { return (0, 0, 0.0); }
    let completed = tasks.iter().filter(|b| b.checked).count();
    let total = tasks.len();
    let pct = (completed as f32 / total as f32) * 100.0;
    (completed, total, pct)
}

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct CourierNoteLike {
    pub id: i64,
    pub title: String,
    pub content: String,
    pub is_pinned: bool,
    pub is_resolved: bool,
    pub linked_location_id: Option<i64>,
}

pub fn filter_notes(
    notes: &[CourierNoteLike],
    query: &str,
    filter_mode: i64,
    location_names: &std::collections::HashMap<i64, String>,
) -> Vec<usize> {
    let q = query.trim().to_lowercase();
    let mut out = Vec::new();
    for (idx, note) in notes.iter().enumerate() {
        let matches_status = match filter_mode {
            1 => !note.is_resolved,
            2 => note.is_resolved,
            _ => true,
        };
        if !matches_status { continue; }
        if !q.is_empty() {
            let title = note.title.to_lowercase();
            let content = note.content.to_lowercase();
            let loc = note.linked_location_id.and_then(|id| location_names.get(&id)).map(|s| s.to_lowercase()).unwrap_or_default();
            if !title.contains(&q) && !content.contains(&q) && !loc.contains(&q) { continue; }
        }
        out.push(idx);
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn round_trip() {
        let s = "# Title\n- item\n[x] done\n[ ] todo\npara";
        let blocks = parse(s);
        assert!(blocks.iter().any(|b| b.kind == NoteType::Heading));
        assert!(blocks.iter().any(|b| b.kind == NoteType::Task && b.checked));
        let ser = serialize(&blocks);
        assert!(ser.contains("[x] done"));
        assert!(ser.contains("[ ] todo"));
    }
}
