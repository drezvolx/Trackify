//! `QueryGuardPolicy`. Pure. No Room/IO. `AdaptiveBudget` reduced to `query_warn_ms`.
use serde::{Deserialize, Serialize};

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct QuerySignal { pub sql: String, pub duration_ms: i64 }

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct QueryVerdict { pub slow: bool, pub signature: String, pub suggestion: Option<String> }

pub const MAX_SIGNATURE: usize = 160;

pub fn evaluate(signal: &QuerySignal, query_warn_ms: i64) -> QueryVerdict {
    if signal.duration_ms < query_warn_ms {
        return QueryVerdict { slow: false, signature: signature_of(&signal.sql), suggestion: None };
    }
    QueryVerdict { slow: true, signature: signature_of(&signal.sql), suggestion: shape_suggestion(&signal.sql).or(Some("Query exceeds budget; check query plan and column selection.".into())) }
}

pub fn evaluate_shape(sql: &str) -> QueryVerdict {
    let suggestion = shape_suggestion(sql);
    QueryVerdict { slow: suggestion.is_some(), signature: signature_of(sql), suggestion }
}

pub fn signature_of(sql: &str) -> String { sql.split_whitespace().collect::<Vec<_>>().join(" ").chars().take(MAX_SIGNATURE).collect() }

fn shape_suggestion(sql: &str) -> Option<String> {
    let upper = sql.to_uppercase();
    let has_like = upper.contains("LIKE");
    let has_order = upper.contains("ORDER BY");
    if has_like && has_order { return Some("Prefix LIKE + ORDER BY: use date >= start AND date < end so the primary key index is used.".into()); }
    if has_like { return Some("Prefix LIKE: consider an equivalent range instead of LIKE '...%'.".into()); }
    if has_order && upper.contains("courier_notes") { return Some("courier_notes ORDER BY without composite index: evaluate (isResolved, isPinned, id).".into()); }
    if has_order && upper.contains("note_photos") { return Some("note_photos ORDER BY: evaluate composite (noteId, sortOrder, id).".into()); }
    if upper.contains("UPDATE") && sql.contains("linkedLocationId") { return Some("UPDATE linkedLocationId without index: evaluate index on that column.".into()); }
    None
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn signature_and_shape() {
        let s = QuerySignal { sql: "SELECT * FROM daily_logs WHERE date LIKE '2026%' ORDER BY date".into(), duration_ms: 50 };
        let v = evaluate(&s, 20);
        assert!(v.slow);
        assert!(v.suggestion.unwrap().contains("Prefix LIKE"));
    }
}
