# In-Memory Ordering System

### Run All Tests

```bash
mvn clean test
```

## How to Run

```bash
mvn spring-boot:run
```

The service runs on:
- `http://localhost:8080`

---

## API

### 1) Submit an Order
**POST** `/api/orders`

Request:
```bash
curl -X POST http://localhost:8080/api/orders \
-H "Content-Type: application/json" \
-d '{
"customerId": "c-100",
"items": [
{ "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 },
{ "itemId": "ITEM-2", "quantity": 1, "unitPrice": 5.00 }
]
}'
```

Response (201 Created):
```json
{
  "id": "generated-uuid",
  "customerId": "c-100",
  "items": [
    { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 },
    { "itemId": "ITEM-2", "quantity": 1, "unitPrice": 5.00 }
  ],
  "subtotal": 26.00,
  "tax": 2.15,
  "total": 28.15,
  "createdAt": "2025-12-15T00:00:00Z",
  "status": "PLACED"
}
```

### 2) Fetch an Order
**GET** `/api/orders/{orderId}`

Example:
```bash
curl http://localhost:8080/api/orders/{orderId}
```

Response (200 OK):
```json
{
  "id": "{orderId}",
  "customerId": "c-100",
  "items": [
    { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 }
  ],
  "subtotal": 21.00,
  "tax": 1.73,
  "total": 22.73,
  "createdAt": "2025-12-15T00:00:00Z",
  "status": "PLACED"
}
```

---

## Cart Management

### 1) View a Cart
**GET** `/api/carts/{customerId}`

```bash
curl http://localhost:8080/api/carts/c-100
```

Response (200 OK):
```json
{
  "customerId": "c-100",
  "items": [],
  "updatedAt": "2025-12-16T00:00:00Z"
}
```

### 2) Add an Item to Cart
**POST** `/api/carts/{customerId}/items`

```bash
curl -X POST http://localhost:8080/api/carts/c-100/items \
  -H "Content-Type: application/json" \
  -d '{
        "itemId": "ITEM-1",
        "quantity": 2,
        "unitPrice": 10.50
      }'
```

Response (201 Created):
```json
{
  "customerId": "c-100",
  "items": [
    { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 }
  ],
  "updatedAt": "2025-12-16T00:00:00Z"
}
```

### 3) Update Item Quantity
**PATCH** `/api/carts/{customerId}/items/{itemId}`

```bash
curl -X PATCH http://localhost:8080/api/carts/c-100/items/ITEM-1 \
  -H "Content-Type: application/json" \
  -d '{ "quantity": 5 }'
```

Response (200 OK):
```json
{
  "customerId": "c-100",
  "items": [
    { "itemId": "ITEM-1", "quantity": 5, "unitPrice": 10.50 }
  ],
  "updatedAt": "2025-12-16T00:00:00Z"
}
```

### 4) Remove an Item from Cart
**DELETE** `/api/carts/{customerId}/items/{itemId}`

```bash
curl -X DELETE http://localhost:8080/api/carts/c-100/items/ITEM-1
```

Response (200 OK):
```json
{
  "customerId": "c-100",
  "items": [],
  "updatedAt": "2025-12-16T00:00:00Z"
}
```

### 5) Checkout (Convert Cart → Order)
**POST** `/api/carts/{customerId}/checkout`

```bash
curl -X POST http://localhost:8080/api/carts/c-100/checkout
```

Response (201 Created):
```json
{
  "id": "generated-uuid",
  "customerId": "c-100",
  "items": [
    { "itemId": "ITEM-1", "quantity": 5, "unitPrice": 10.50 }
  ],
  "subtotal": 52.50,
  "tax": 4.33,
  "total": 56.83,
  "createdAt": "2025-12-16T00:00:00Z",
  "status": "PLACED"
}
```

---

## Pricing & Order Total Calculation

This project now calculates a full pricing breakdown for each order:

- **subtotal**: sum of (unitPrice × quantity) for all items
- **tax**: subtotal × configured tax rate
- **total**: subtotal + tax

### Tax configuration
Tax rate is configured in `src/main/resources/application.yml`:

```yaml
order:
  tax:
    rate: 0.0825
```

### Example (place order)
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "c-100",
    "items": [
      { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 },
      { "itemId": "ITEM-2", "quantity": 1, "unitPrice": 5.00 }
    ]
  }'
```

---

## Inventory Check & Reservation

## Task 1: Order Status + Cancel + Basic Order History

### Curl examples

Create an order:

```bash
curl -s -X POST "http://localhost:8080/api/orders" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cust-1",
    "items": [
      { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 },
      { "itemId": "ITEM-2", "quantity": 1, "unitPrice": 5.00 }
    ]
  }'
```

Cancel an order:

```bash
curl -s -X POST "http://localhost:8080/api/orders/<ORDER_ID>/cancel"
```

Fetch order history for a customer:

```bash
curl -s "http://localhost:8080/api/customers/cust-1/orders"
```

## Task 2: Order History Filtering + Paging

### History endpoint

`GET /api/customers/{customerId}/orders`

### Curl examples

Fetch first page (default sorting is newest first):

```bash
curl -s "http://localhost:8080/api/customers/cust-1/orders?limit=2&offset=0"
```

Filter by status:

```bash
curl -s "http://localhost:8080/api/customers/cust-1/orders?status=CANCELLED"
```

Filter by date range (day-inclusive when using yyyy-MM-dd):

```bash
curl -s "http://localhost:8080/api/customers/cust-1/orders?from=2025-01-01&to=2025-12-31"
```

Invalid examples (should return 400):

```bash
curl -s "http://localhost:8080/api/customers/cust-1/orders?status=NOPE"
curl -s "http://localhost:8080/api/customers/cust-1/orders?from=2025-12-31&to=2025-01-01"
```

## Promotions (Coupons)

### Create promotions (business/admin API)

Create a flat **5% off** promotion (global):

```bash
curl -s -X POST "http://localhost:8080/api/admin/promotions/percent"   -H "Content-Type: application/json"   -d '{ "code": "SAVE5", "percentOff": 5.0, "expiresAt": "2026-01-01T00:00:00Z" }'
```

Create a **Buy 1 Get 1** promotion for a specific item (item-level):

```bash
curl -s -X POST "http://localhost:8080/api/admin/promotions/bogo"   -H "Content-Type: application/json"   -d '{ "code": "B1G1-ITEM1", "itemId": "ITEM-1", "expiresAt": "2026-01-01T00:00:00Z" }'
```

List active promotions in memory:

```bash
curl -s "http://localhost:8080/api/admin/promotions"
```

### Use promotions on direct order creation

```bash
curl -s -X POST "http://localhost:8080/api/orders"   -H "Content-Type: application/json"   -d '{ "customerId": "cust-1", "couponCode": "SAVE5", "items": [ { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.00 } ] }'
```

### Use promotions on cart checkout

```bash
curl -s -X POST "http://localhost:8080/api/carts/cust-1/checkout?couponCode=B1G1-ITEM1"
```

### Invalid promotion code

```bash
curl -s -X POST "http://localhost:8080/api/orders"   -H "Content-Type: application/json"   -d '{ "customerId": "cust-1", "couponCode": "NOPE", "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 } ] }'
```

---

## Order Expiration

1. **Configure short timeout**:
   ```yaml
   order:
     expiration:
       timeout: 2m
       check-interval: 30s
   ```

2. **Create an order**:
   ```bash
   curl -X POST http://localhost:8080/api/orders \
     -H "Content-Type: application/json" \
     -d '{
       "customerId": "demo-customer",
       "items": [
         { "itemId": "ITEM-1", "quantity": 3, "unitPrice": 10.00 }
       ]
     }'
   ```

3. **Check order status immediately**:
   ```bash
   curl http://localhost:8080/api/orders/{orderId}
   # Response: "status": "PLACED"
   ```

4. **Wait 2-3 minutes** (past timeout + next scheduler run)

5. **Check order status again**:
   ```bash
   curl http://localhost:8080/api/orders/{orderId}
   # Response: "status": "EXPIRED"
   ```

6. **Verify inventory was released**:
   - Create another order with the same items
   - Inventory should be available again

7. **Check order history**:
   ```bash
   curl http://localhost:8080/api/customers/demo-customer/orders
   ```

## Bug Fixes & Improvements

This section documents the bugs that were identified and fixed in the codebase:

### 1. **Inventory Replacement Bug**
**Issue:** `InventoryService.addStock()` was creating a new `InventoryItem` and saving it, which replaced existing inventory instead of adding to it.

**Impact:** Adding stock to an existing item would overwrite the available quantity instead of incrementing it.

**Fix:**
- Modified `InventoryService.addStock()` to check if item exists
- Added `InventoryItem.addStock()` method to safely increment available quantity
- Added validation to ensure quantity is greater than 0

**Test Coverage:** `InventoryServiceTest` and `InventoryItemTest`

---

### 2. **Inventory Release Validation Bug** 
**Issue:** `InventoryItem.release()` did not validate that sufficient reserved quantity exists before releasing.

**Impact:** Could result in negative reserved inventory counts if release was called incorrectly.

**Fix:**
- Added validation in `InventoryItem.release()` to check `reserved >= quantity`
- Throws `IllegalStateException` if trying to release more than reserved
- Added validation for positive quantity

**Test Coverage:** `InventoryItemTest`

---

### 3. **Order Cancellation Status Bug** 
**Issue:** `OrderService.cancel()` only checked if order was already CANCELLED, but didn't prevent canceling an EXPIRED order.

**Impact:** Canceling an expired order would release inventory twice (once during expiration, once during cancellation), creating phantom inventory.

**Fix:**
- Added check for EXPIRED status in `OrderService.cancel()`
- Throws `BadRequestException` if attempting to cancel an expired order
- Maintains idempotent behavior for already-cancelled orders

**Test Coverage:** `OrderCancellationTest`

---

### 4. **Cart Thread Safety Issue** 
**Issue:** `Cart` class used non-thread-safe `LinkedHashMap` for storing cart items.

**Impact:** Under concurrent access (user adding items from multiple devices/tabs), could cause:
- Lost updates
- Corrupted cart state
- `ConcurrentModificationException`

**Fix:**
- Wrapped `LinkedHashMap` with `Collections.synchronizedMap()`
- Modified `getItems()` to return a snapshot (defensive copy) to prevent iteration issues
- Maintains insertion order while ensuring thread safety

**Test Coverage:** `CartThreadSafetyTest` (includes extensive concurrency tests)

---

### 5. **Cart Testability Issue**
**Issue:** `Cart` class directly called `Instant.now()` instead of using an injectable `Clock`.

**Impact:** Made it difficult to test time-dependent behavior in unit tests.

**Fix:**
- Added `Clock` parameter to `Cart` constructor
- Updated `CartRepository` to inject `Clock` when creating cart instances
- Modified `updateModifiedTimestamp()` to use injected clock
- Consistent with `OrderService` which already used injectable `Clock`

**Test Coverage:** `CartClockTest`

---

