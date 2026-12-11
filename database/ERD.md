
# MediChannel ERD (logical relationships)

```mermaid
erDiagram
  USERS ||--o| PATIENTS : profile
  USERS ||--o| DOCTORS : profile
  SPECIALISATIONS ||--o{ DOCTORS : classifies
  DOCTORS ||--o{ SESSIONS : conducts
  ROOMS ||--o{ SESSIONS : hosts
  SESSIONS ||--o{ APPOINTMENTS : contains
  PATIENTS ||--o{ APPOINTMENTS : books
  APPOINTMENTS ||--o| CONSULTATIONS : has
  CONSULTATIONS ||--o{ CHAT_MESSAGES : contains
  USERS ||--o{ NOTIFICATIONS : receives
  APPOINTMENTS ||--o| FEEDBACK : receives
  USERS ||--o{ NOTICES : publishes
  USERS ||--o{ AUDIT_LOGS : performs
```
