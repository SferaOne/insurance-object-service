# Insurance Object Service

Master storage for insured objects. It stores object data independently from Policy and returns a stable UUIDv7 reference.

Supported object types are intentionally open (`VEHICLE`, `RESIDENTIAL_REAL_ESTATE`, `CARGO`, ...). Domain-specific validation can be added per type later without changing Policy relations.

## NATS integration
- input: `insurance-object.create.requested`
- output: `insurance-object.resolved`
- stream: `INSURANCE_OBJECT_INTEGRATION`
- idempotency key: `requestId`

## API
- `POST /api/objects`
- `GET /api/objects/{id}`
- `PATCH /api/objects/{id}`

Default port: `8092`.
