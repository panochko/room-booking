# Threat model and verification

## Before
The API had no authentication: anyone could manage rooms, read all bookings with their owners' emails and cancel
other people's bookings by iterating over ids. The owner's email came from the request body, so any address could be supplied.

## STRIDE
| Threat | Example | Mitigation | Test (SecurityIT) |
|---|---|---|---|
| Spoofing | booking in someone else's name, forged token | the owner is taken from the signed JWT | forgedTokenIsRejected |
| Spoofing | password guessing | BCrypt, lockout after 5 failures within 15 minutes | passwordGuessingIsThrottled |
| Tampering | cancelling someone else's booking (IDOR) | ownership check | userCannotReadOrCancelForeignBooking |
| Information disclosure | other users' emails in search | server-side filter by owner | searchNeverLeaksForeignBookings |
| Elevation of privilege | a user modifies rooms | ADMIN role | userCannotManageRooms |
| Information disclosure | passwords in the repository | secrets from environment variables | |
| Elevation of privilege | root in the container | dedicated user in the Dockerfile | Semgrep |

## Semgrep (java, dockerfile, docker-compose rules from semgrep-rules)
Before: 3 findings (running as root and two unpinned base images). After: 2 (images are not pinned by digest, accepted).
Semgrep did not detect the missing authorization: logic flaws like this were found by manual review.

## Residual risks
- Email is not verified at registration.
- The attempt counter is kept in the memory of a single instance; it does not stop brute force from different IPs.
- An issued token cannot be revoked before its 30 minutes expire.
- No TLS: a reverse proxy is needed.
- DAST (OWASP ZAP) and dependency scanning have not been performed.
