# REST API Reference — VinFast-BE (`/api/v1`)

Interactive OpenAPI / Swagger UI (Bearer JWT): `http://localhost:8080/swagger-ui/index.html`

## 1. Auth & Profile (`/api/v1/auth`)
| Method | Path | Access | Summary |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/login` | Public | Authenticate & receive JWT access + refresh tokens |
| `POST` | `/auth/register` | Public | Register `CLIENT` account |
| `POST` | `/auth/refresh` | Public | Rotate JWT using valid refresh token |
| `POST` | `/auth/logout` | Authenticated | Revoke refresh token |
| `POST` | `/auth/forgot-password` | Public | Send 6-digit HTML OTP via Mailpit SMTP |
| `POST` | `/auth/reset-password` | Public | Verify OTP and reset password |
| `GET` | `/auth/me` | Authenticated | Current user profile & roles |
| `PUT` | `/auth/me` | Authenticated | Update own profile / avatar |
| `POST` | `/auth/me/password` | Authenticated | Change own password |

## 2. Public Customer Portal (`/api/v1/portal`)
| Method | Path | Access | Summary |
| :--- | :--- | :--- | :--- |
| `GET` | `/portal/warranty-lookup?vin=...` | Public | Look up vehicle warranty status & claim history by VIN |
| `GET` | `/portal/preorder-lookup?code=...` | Public | Look up B2C preorder deposit status |
| `POST` | `/portal/appointments` | Public | Self-book service maintenance appointment |

## 3. PreOrders & Online Payments
| Method | Path | Access | Summary |
| :--- | :--- | :--- | :--- |
| `POST` | `/preorders` | Public | Submit B2C vehicle deposit (no `temporaryPassword` exposed) |
| `GET` | `/preorders` | `ADMIN`, `EVM_STAFF`, `FLEET_MANAGER`, `DISPATCHER` | List/filter B2C preorders |
| `PATCH` | `/preorders/{id}/status` | Admin/Staff | Update preorder status |
| `POST` | `/preorders/{id}/convert` | Admin/Staff | Convert confirmed preorder to a `Booking` |
| `POST` | `/payments/checkout` | Authenticated | Create VNPay / MoMo / Stripe checkout session (HMAC or Sandbox) |
| `GET` | `/payments/transactions` | Authenticated | List payment transactions |
| `POST` | `/payments/sandbox/confirm` | Public (Sandbox only) | Confirm local sandbox payment |
| `POST` | `/payments/webhooks/{provider}` | Public (HMAC verified) | Idempotent webhook for `vnpay`, `momo`, `stripe` |

## 4. Fleet, Bookings, Clients, Drivers, Calendar & Financials
| Prefix | Methods | Summary |
| :--- | :--- | :--- |
| `/vehicles`, `/sc/vehicles` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH /mileage` | Multi-brand fleet CRUD, real `/cars/*.jpg`, unique plates, warranty status |
| `/sc/vehicles/{id}/parts` | `GET`, `POST`, `DELETE` | Installed serialized components & warranty terms |
| `/bookings` | `GET`, `POST`, `PUT`, `DELETE`, status actions | Rental/fleet booking lifecycle |
| `/clients` | `GET`, `POST`, `PUT`, `DELETE` | Fleet client profiles |
| `/drivers` | `GET`, `POST`, `PUT`, `DELETE` | Driver profiles & duty status |
| `/calendar/events` | `GET`, `POST`, `DELETE` | DB-backed `calendar_events` + bookings + appointments |
| `/financials/overview` | `GET` | Real VNĐ revenue/expense aggregations |
| `/invoices` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH /{id}/pay` | Invoices & payment marking |
| `/expenses` | `GET`, `POST`, `PUT`, `DELETE` | Operating expenses |

## 5. Warranty, Supply Chain, Campaigns, Policies & Appointments
| Prefix | Access Notes | Summary |
| :--- | :--- | :--- |
| `/evm/claims` | `ADMIN`, `EVM_STAFF`, `FLEET_MANAGER` | Review, filter by `status`, approve, reject claims |
| `/sc/claims` | `ADMIN`, `SC_STAFF`, `SC_TECHNICIAN`, `EVM_STAFF` | Create, submit, assign, complete claims |
| `/sc/claims/technicians` | `ADMIN`, `EVM_STAFF`, `SC_STAFF`, `FLEET_MANAGER` | Safe technician directory (no admin PII leak) |
| `/claims/{id}/attachments` & `/attachments/{id}` | Authenticated | Upload, list, download, delete diagnostic attachments |
| `/evm/parts` | Read: SC/EVM/Admin · Write: EVM/Admin | Master parts catalog (incl. `POWERTRAIN`) |
| `/sc/inventory` | Read: EVM/SC/Admin · Write: SC/Admin | Service center inventory & stock adjustments |
| `/evm/allocations` | Read: SC/EVM/Admin · Ship: EVM · Receive: SC | Supply chain allocations (`PENDING`→`SHIPPED`→`RECEIVED`) |
| `/evm/campaigns`, `/campaigns` | Authenticated (write gated) | Service campaigns & recalls |
| `/warranty-policies` | Authenticated (write gated) | Coverage policies (`BATTERY_AND_POWERTRAIN`, etc.) |
| `/sc/appointments` | Authenticated | Service center appointment scheduling |

## 6. Realtime Telemetry, Chat, AI, Reports, Admin & Audit
| Prefix | Summary |
| :--- | :--- |
| `/tracking/vehicles`, `/tracking/charging-stations` | GPS snapshot & V-GREEN stations + STOMP `/topic/telemetry/fleet` |
| `/messages/**` | Conversations & history + STOMP `/app/chat.sendMessage` → `/topic/messages.{id}` |
| `/ai/predict/{vehicleId}` | Failure risk scoring using real `VehicleRepository` counts |
| `/reports/*`, `/dashboard` | KPI overview & CSV/PDF report exports |
| `/admin/**` | User & role administration (`ADMIN` / `SUPER_ADMIN`) |
| `/audit/logs` | `@Auditable` audit trail (`ADMIN` / `SUPER_ADMIN`) |
| `/actuator/health`, `/actuator/info` | Health & build metadata (public) |
