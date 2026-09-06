# Security

Only the current pre-release branch is maintained at present. No formal security audit has been completed.

Do not post personal receipts, documents, credentials or exploit payloads containing user data in a public issue. Use [GitHub private vulnerability reporting](https://github.com/rajeshravi2004/Pocketloom/security/advisories/new), which is enabled for this repository. The publisher must provide a monitored support/privacy contact before app distribution. If private reporting is unavailable, open a content-free issue requesting a private reporting channel.

Security-sensitive changes must preserve: no implicit uploads, validated scoped URI access, bounded decoding, no logging of content, no secrets in source, minimal exported components, explicit destructive/external action confirmation, and truthful runtime/backend reporting.

Downloaded models are provider-managed data, not executable code. Android private storage is not a defense against a compromised operating system. Google SDK diagnostics and supply-chain updates require review against current disclosures before a release.
