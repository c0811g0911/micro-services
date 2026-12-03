# Spring Boot Microservices Demo

Một demo chạy thật, đầy đủ các thành phần thường gặp trong một hệ microservices Spring Boot:

| Thành phần | Công nghệ | Chạy bằng |
|---|---|---|
| Service Registry / Discovery | Netflix Eureka Server | Maven |
| Centralized Config | Spring Cloud Config Server | Maven |
| API Gateway | Spring Cloud Gateway | Maven |
| Business service #1 | `product-service` | Maven |
| Business service #2 | `order-service` (gọi product-service qua Eureka) | Maven |
| Authentication/Authorization | Keycloak (OIDC, realm roles) | Docker |
| Centralized logs | Loki + Promtail | Docker |
| Distributed tracing | Tempo (nhận span theo chuẩn Zipkin) | Docker |
| Dashboard | Grafana | Docker |

## Kiến trúc

```
                        ┌─────────────┐
            JWT (Keycloak)│   Keycloak  │  (docker, :8080)
                 ▲        └─────────────┘
                 │
   curl/Postman  │
        │        │
        ▼        │
 ┌──────────────────┐        register/discover        ┌──────────────────┐
 │   API Gateway     │◄───────────────────────────────►│  Eureka Server    │
 │   :19000          │                                  │  :8761            │
 └──────────────────┘                                  └──────────────────┘
        │ lb://product-service                                   ▲
        │ lb://order-service                                     │ register
        ▼                                                        │
 ┌──────────────────┐   WebClient (lb://product-service)  ┌──────────────────┐
 │  order-service     │ ───────────────────────────────►  │  product-service  │
 │  :18082             │   (forward Authorization header)   │  :18081             │
 └──────────────────┘                                      └──────────────────┘
        ▲                                                           ▲
        └───────────────────────┬───────────────────────────────────┘
                                 │ spring.config.import
                                 ▼
                         ┌──────────────────┐
                         │  Config Server     │  :8888 (Maven)
                         └──────────────────┘

 Logs (./*/logs/*.log) ──► Promtail ──► Loki ──┐
 Traces (zipkin:9411)  ───────────────► Tempo ─┼──► Grafana :3000
                                                ┘
```

Mỗi service tự validate JWT do Keycloak phát hành (defense-in-depth), không chỉ tin tưởng Gateway.
Role `ADMIN` trong token mới được phép `POST /api/products`; mọi role hợp lệ đều gọi được các API còn lại.

## 1. Chuẩn bị trước buổi presentation (làm trước, không demo live)

```bash
cd /Users/huytran/workspace/microservices
mvn -q -DskipTests package   # build trước để lúc demo không phải chờ Maven download
```

## 2. Thứ tự chạy lúc demo

### Bước A — Hạ tầng Docker (Keycloak + Grafana/Loki/Tempo/Promtail)

```bash
cd docker
docker compose up -d
cd ..
./scripts/setup-keycloak.sh   # tạo realm, client, roles, 2 user demo
```

Script `setup-keycloak.sh` tự đợi Keycloak sẵn sàng rồi tạo:
- Realm `microservices-demo`
- Client public `microservices-client` (bật Direct Access Grants để lấy token bằng `curl`)
- Role `USER`, `ADMIN`
- User `alice/alice123` (role USER), `admin-user/admin123` (role USER + ADMIN)

### Bước B — 5 service Spring Boot (mỗi service 1 terminal, **đúng thứ tự**)

```bash
# Terminal 1
cd config-server && mvn spring-boot:run

# Terminal 2 (đợi config-server lên xong, ~10s)
cd eureka-server && mvn spring-boot:run

# Terminal 3
cd product-service && mvn spring-boot:run

# Terminal 4
cd order-service && mvn spring-boot:run

# Terminal 5
cd api-gateway && mvn spring-boot:run
```

> Lý do thứ tự: config-server và eureka-server là hạ tầng; 3 service còn lại đọc config
> từ config-server (`spring.config.import=optional:configserver:...`) và tự đăng ký vào Eureka.
> Dùng `optional:` nên service vẫn chạy được (dùng giá trị mặc định) nếu bạn lỡ chạy sai thứ tự.

Kiểm tra nhanh:
- Eureka dashboard: http://localhost:8761 → phải thấy API-GATEWAY, PRODUCT-SERVICE, ORDER-SERVICE
- Config server trả config thô: `curl localhost:8888/product-service/default`

## 3. Kịch bản demo (15–20 phút)

**(1) Giới thiệu kiến trúc (2 phút)** — dùng sơ đồ trên.

**(2) Service Registry / Discovery (2 phút)**
- Mở http://localhost:8761, chỉ 3 service đã đăng ký.
- Giải thích: `order-service` gọi `product-service` bằng tên logic `product-service`,
  không hardcode host:port — Eureka + Spring Cloud LoadBalancer tự resolve.

**(3) Config Server (2 phút)**
```bash
curl -s localhost:8888/product-service/default | jq .
```
Chỉ ra `demo.welcome-message`, `server.port`, `eureka.client...` đều lấy từ
`config-server/src/main/resources/config/*.yml`, không nằm trong code từng service.

**(4) Không có token → bị chặn ở Gateway (1 phút)**
```bash
curl -i localhost:19000/api/products
# -> 401 Unauthorized
```

**(5) Lấy token từ Keycloak (2 phút)**
```bash
TOKEN=$(./scripts/get-token.sh alice alice123)
echo $TOKEN | cut -d. -f2 | base64 -d 2>/dev/null | jq .   # xem payload JWT, chỉ realm_access.roles=[USER]
```

**(6) Gọi qua Gateway với token (2 phút)**
```bash
curl -s -H "Authorization: Bearer $TOKEN" localhost:19000/api/products | jq .
```

**(7) Phân quyền theo role (2 phút)**
```bash
# alice chỉ có role USER -> bị 403 khi tạo sản phẩm
curl -i -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Webcam","price":29.9,"stock":5}' localhost:19000/api/products

# admin-user có role ADMIN -> tạo được
ADMIN_TOKEN=$(./scripts/get-token.sh admin-user admin123)
curl -s -X POST -H "Authorization: Bearer $ADMIN_TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Webcam","price":29.9,"stock":5}' localhost:19000/api/products | jq .
```

**(8) Gọi liên service qua Gateway (2 phút)**
```bash
curl -s -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}' localhost:19000/api/orders | jq .
```
Giải thích: `api-gateway` → `order-service` → (forward JWT) → `product-service`,
mỗi hop đều tự validate JWT độc lập.

**(9) Quan sát (nếu còn thời gian, 3–5 phút)**
- Grafana: http://localhost:3000 (anonymous admin, không cần login)
  - **Explore → Loki**: filter `{service="order-service"}`, chỉ log kèm `traceId`.
  - **Explore → Tempo**: tìm trace vừa tạo bằng service graph, thấy span
    `api-gateway → order-service → product-service`.

## Troubleshooting

- **401 ở mọi endpoint của product/order-service dù gateway cho qua**: service đó chưa
  lấy được `keycloak.issuer-uri` từ config-server — kiểm tra config-server đã chạy trước chưa.
- **Eureka dashboard trống**: service chưa kịp heartbeat (chu kỳ ~30s) — chờ thêm hoặc kiểm tra log.
- **`get-token.sh` lỗi "python3: command not found"**: thay bằng `jq -r .access_token` nếu máy có `jq`.
- **Promtail không thấy log**: log chỉ xuất hiện sau khi service start lần đầu
  (mỗi service tự tạo `<module>/logs/<service>.log` khi chạy bằng `mvn spring-boot:run`
  từ đúng thư mục module đó).

## Dừng demo

```bash
# Ctrl+C từng terminal Spring Boot
cd docker && docker compose down
```


http://localhost:8080/realms/microservices-demo/.well-known/openid-configuration