# Modelo de Dados Oficial — Guimágua (Firestore & Storage)

Este documento descreve a estrutura oficial do modelo de dados partilhado entre a Web e as Aplicações Android da Guimágua.

---

## Coleções do Cloud Firestore

### 1. `users/{uid}`
Representa os utilizadores do sistema (Admins, Clientes, Técnicos, Comerciais).
- `email` (string)
- `name` (string)
- `role` (string enum: `admin` | `client` | `technician` | `commercial`)
- `specialties` (array de strings)
- `fcm_token` (string)
- `is_active` (boolean)
- *(propostos)*: `phone` (string), `vehicle_plate` (string), `created_at` (timestamp), `updated_at` (timestamp)

### 2. `clients/{clientId}`
Fichas de clientes da Guimágua.
- `user_id` (string, referência a `users/{uid}`)
- `name` (string)
- `email` (string)
- `phone` (string)
- `address` (string)
- `is_active` (boolean)
- *(propostos)*: `nif` (string), `notes` (string), `created_at` (timestamp), `updated_at` (timestamp)

### 3. `pools/{poolId}`
Piscinas associadas a clientes.
- `client_id` (string, referência a `clients/{clientId}`)
- `local_address` (string)
- `dimensions` (string)
- `volume_m3` (number, > 0)
- `treatment_type` (string)
- `equipment` (array de strings)
- *(propostos)*: `name` (string), `is_active` (boolean), `notes` (string), `created_at` (timestamp), `updated_at` (timestamp)

### 4. `services/{serviceId}`
Catálogo de serviços oferecidos.
- `name` (string)
- `type` (string enum: `maintenance` | `repair` | `commercial_survey`)
- `default_duration_min` (number)
- `checklist_template` (array de strings)
- `is_active` (boolean)
- *(propostos)*: `description` (string), `base_price` (number), `base_consumables` (array de `{consumable_id, quantity}`), `created_at` (timestamp), `updated_at` (timestamp)

### 5. `consumables/{consumableId}`
Inventário de consumíveis/produtos químicos.
- `name` (string)
- `unit` (string)
- `stock_quantity` (number)
- `projected_stock` (number)
- `is_active` (boolean)
- *(propostos)*: `description` (string), `unit_price` (number), `min_stock` (number), `sku` (string), `category` (string), `supplier` (string), `created_at` (timestamp), `updated_at` (timestamp)

### 6. `appointments/{appointmentId}`
Agendamentos de visitas técnicas / intervenções.
- `pool_id` (string)
- `tech_id` (string)
- `service_id` (string)
- `date` (timestamp)
- `checkin_timestamp` (timestamp)
- `status` (string enum: `scheduled` | `in_progress` | `completed` | `cancelled`)
- `checklist_results` (map/object)
- `notes` (string)
- `anomaly_reported` (boolean)
- `photo_paths` (array de strings - caminhos no Storage)
- `report_pdf_path` (string - caminho no Storage)
- *(propostos)*: `consumables_used` (array de `{consumable_id, quantity_used}`), `end_date` (timestamp), `client_id` (string), `ticket_id` (string), `client_name` (string), `tech_name` (string), `created_at` (timestamp), `updated_at` (timestamp)

### 7. `tickets/{ticketId}`
Pedidos de assistência ou contacto submetidos pelos clientes.
- `client_id` (string)
- `pool_id` (string)
- `category` (string)
- `description` (string)
- `status` (string enum: `pending` | `in_analysis` | `responded`)
- `priority` (string)
- `photo_paths` (array de strings - caminhos no Storage)
- `created_at` (timestamp)
- *(propostos)*: `response_message` (string), `responded_at` (timestamp), `updated_at` (timestamp), `appointment_id` (string)

### 8. `pool_readings/{readingId}`
Leituras de parâmetros de água das piscinas.
- `appointment_id` (string)
- `pool_id` (string)
- `ph_level` (number: 6.8–8.2)
- `chlorine_ppm` (number: 0.5–3.0)
- `temperature_c` (number: 0–45)
- `salinity_gl` (number)
- `timestamp` (timestamp)

### 9. `settings/alert_thresholds`
Limiares globais de alerta de parâmetros de piscina.
- `ph_min` (number)
- `ph_max` (number)
- `chlorine_min_ppm` (number)
- `chlorine_max_ppm` (number)
- `temperature_min_c` (number)
- `temperature_max_c` (number)
- `updated_at` (timestamp)
- `updated_by` (string)

---

## Estrutura do Firebase Storage

- `tickets/{ticketId}/...`
- `appointments/{appointmentId}/photos/...`
- `appointments/{appointmentId}/survey/...`
- `appointments/{appointmentId}/report.pdf`
