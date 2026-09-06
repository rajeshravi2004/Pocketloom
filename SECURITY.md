# Security

Only the current pre-release branch is maintained at present. No formal security audit has been completed.

Do not post personal receipts, documents, credentials or exploit payloads containing user data in a public issue. Once a GitHub repository is published, use its private vulnerability reporting feature. The publisher must enable it and provide a monitored contact before distribution. If private reporting is unavailable, open a content-free issue requesting a private reporting channel.

Security-sensitive changes must preserve: no implicit uploads, validated scoped URI access, bounded decoding, no logging of content, no secrets in source, minimal exported components, explicit destructive/external action confirmation, and truthful runtime/backend reporting.

Downloaded models are provider-managed data, not executable code. Android private storage is not a defense against a compromised operating system. Google SDK diagnostics and supply-chain updates require review against current disclosures before a release.
