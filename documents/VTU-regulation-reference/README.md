# VTU Regulation Verification Reference

All VTU scheme rules (`2010`, `2015`, `2017`, `2018`, `2021`, `2022`, `2025`, and future schemes) MUST be verified against official Visvesvaraya Technological University (VTU), Belagavi circulars before marking `scheme_versions.verification_status = 'VERIFIED'`.

## Guardrails
1. Provisional starting configurations (such as `CGPA * 10` vs `(CGPA - 0.75) * 10`, CIE/SEE splits, grade scales, and first-year backlog credit limits) are stored as `AWAITING_VERIFICATION` until an authorized academic administrator attaches the official circular reference (`official_source_reference` and `source_document_path`).
2. Never invent VTU subject codes, credits, or progression rules.
