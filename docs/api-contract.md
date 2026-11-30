# Zyra Backend – REST API Contract & Integration Specification

**Version:** 1.0 (Phase 11B Core Scalability Baseline)
**Base URL:** `http://localhost:8080`
**Protocol:** HTTP/1.1 & JSON (`application/json`)
**Security:** Stateless Bearer JWT (`Authorization: Bearer <token>`)

---

## 1. Overview and Architecture

The Zyra backend provides a high-performance, stateless REST API engineered with Spring Boot 3.5, Spring Security 6, and Spring Data JPA over PostgreSQL. All endpoints follow standard REST conventions and enforce strict data isolation and privacy boundaries.

### 1.1 Authentication & Authorization

All endpoints require a valid JWT bearer token in the `Authorization` header, except for explicit public entry points:

- **Public Endpoints (No Authentication Required):**
  - `GET /api/health`
  - `POST /api/auth/register`
  - `POST /api/auth/login`
- **Protected Endpoints:**
  - All other `/api/**` endpoints require:
    ```http
    Authorization: Bearer <JWT_TOKEN>
    ```
  - Unauthenticated requests receive HTTP `401 Unauthorized`:
    ```json
    {
      "message": "Unauthorized"
    }
    ```

---

## 2. Standardized Pagination Specification

All collection-returning endpoints implement database-level pagination powered by Spring Data JPA. Unpaginated collection queries are prohibited to ensure scalability and predictable memory usage.

### 2.1 Request Parameters

| Parameter | Type | Default | Constraint | Description |
|---|---|---|---|---|
| `page` | `int` | `0` | $\ge 0$ | Zero-indexed page number |
| `size` | `int` | `20` | $1 \le \text{size} \le 100$ | Number of records per page |

- **Strict Validation:** Invalid parameters are strictly rejected with HTTP `400 Bad Request` (never silently clamped):
  - `page < 0`: `"Page index must not be less than zero"`
  - `size < 1`: `"Page size must not be less than one"`
  - `size > 100`: `"Page size must not exceed 100"`

### 2.2 Reusable Response DTO (`PagedResponse<T>`)

All paginated endpoints wrap records in `PagedResponse<T>`:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 20,
  "totalElements": 45,
  "totalPages": 3,
  "first": true,
  "last": false,
  "hasNext": true,
  "hasPrevious": false
}
```

#### Field Semantics:
- `content`: Array of elements of type `T` on the current page.
- `page`: Current zero-indexed page number.
- `size`: Requested page size.
- `totalElements`: Total number of matching records in the entire database.
- `totalPages`: Total number of pages available (`ceil(totalElements / size)`).
- `first`: `true` if this is the first page (`page == 0`).
- `last`: `true` if this is the last page (`page == totalPages - 1` or empty).
- `hasNext`: `true` if there are subsequent pages available.
- `hasPrevious`: `true` if there are preceding pages available.

### 2.3 Deterministic Sorting & Tie-Breaking

To eliminate duplicate records across page boundaries during rapid pagination, every collection query uses fixed, deterministic database-level sorting with `id` as the final tie-breaker:

| Collection Endpoint | Deterministic Sort Order | Rationale |
|---|---|---|
| `GET /api/feed` | `createdAt DESC, id DESC` | Reverse chronological feed |
| `GET /api/posts/me` | `createdAt DESC, id DESC` | Newest user posts first |
| `GET /api/users/{userId}/posts` | `createdAt DESC, id DESC` | Newest creator posts first |
| `GET /api/posts/{postId}/comments` | `createdAt ASC, id ASC` | Chronological conversation thread |
| `GET /api/users/{userId}/followers` | `createdAt DESC, id DESC` | Most recent followers first |
| `GET /api/users/{userId}/following` | `createdAt DESC, id DESC` | Most recently followed users first |
| `GET /api/notifications` | `createdAt DESC, id DESC` | Newest notifications first |
| `GET /api/notifications/unread` | `createdAt DESC, id DESC` | Newest unread notifications first |
| `GET /api/users/search` | `username ASC, id ASC` | Alphabetical directory listing |

---

## 3. Standardized Error Handling

All controller errors produce standardized JSON structures conforming to `ErrorResponse`:

```json
{
  "timestamp": "2026-11-30T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Page size must not exceed 100",
  "path": "/api/feed"
}
```

### Common HTTP Status Codes:
- `200 OK`: Request succeeded.
- `201 Created`: Resource successfully created (`Location` or response body included).
- `204 No Content`: Action succeeded with no body (e.g., delete post, unfollow).
- `400 Bad Request`: Validation failure, invalid query parameters, or missing required fields.
- `401 Unauthorized`: Missing, invalid, or expired JWT token.
- `403 Forbidden`: Authenticated user lacks permission to modify or access target resource.
- `404 Not Found`: Target resource does not exist.
- `409 Conflict`: Unique constraint violation (e.g. duplicate username, duplicate like/follow).

---

## 4. Complete Endpoint Reference (29 Endpoints)

---

### 4.1 System & Health (1 Endpoint)

#### `GET /api/health`
- **Auth:** Public
- **Description:** Checks application and database liveness.
- **Response (200 OK):**
  ```json
  "Zyra Backend is running"
  ```

---

### 4.2 Authentication (2 Endpoints)

#### `POST /api/auth/register`
- **Auth:** Public
- **Description:** Registers a new user account. Returns safe `RegisterResponse` (never exposes `passwordHash`).
- **Request Body:**
  ```json
  {
    "username": "jane_doe",
    "email": "jane@example.com",
    "password": "StrongPassword123!",
    "displayName": "Jane Doe"
  }
  ```
- **Response (201 Created):**
  ```json
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "username": "jane_doe",
    "email": "jane@example.com",
    "displayName": "Jane Doe",
    "bio": null,
    "profilePictureUrl": null,
    "status": "ACTIVE",
    "createdAt": "2026-11-30T12:00:00"
  }
  ```
- **Errors:**
  - `400 Bad Request`: Validation failure (blank fields, invalid email format, password < 8 chars).
  - `409 Conflict`: `"Username already exists"` or `"Email already exists"`.

#### `POST /api/auth/login`
- **Auth:** Public
- **Description:** Authenticates user credentials and issues a signed JWT.
- **Request Body:**
  ```json
  {
    "username": "jane_doe",
    "password": "StrongPassword123!"
  }
  ```
- **Response (200 OK):**
  ```json
  {
    "message": "Login successful",
    "username": "jane_doe",
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
  ```
- **Errors:**
  - `401 Unauthorized`: `"Invalid username or password"`.

---

### 4.3 Profile Architecture & User Search (5 Endpoints)

Consolidated under `UserProfileController`. Enforces strict separation between private self profile (`ProfileResponse`) and public user profile (`UserProfileResponse`).

#### `GET /api/profile`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves the authenticated user's own complete private profile, including email, account status, and computed social metrics.
- **Response (200 OK):**
  ```json
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "username": "jane_doe",
    "email": "jane@example.com",
    "displayName": "Jane Doe",
    "bio": "Software engineer & photographer",
    "profilePictureUrl": "https://example.com/avatar.jpg",
    "status": "ACTIVE",
    "createdAt": "2026-11-30T12:00:00",
    "followersCount": 142,
    "followingCount": 85,
    "postsCount": 24
  }
  ```

#### `GET /api/users/{userId}/profile`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves public profile information for any user. Strictly omits `email`, `status`, and `passwordHash`.
- **Path Parameter:** `userId` (`UUID`)
- **Response (200 OK):**
  ```json
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "username": "jane_doe",
    "displayName": "Jane Doe",
    "bio": "Software engineer & photographer",
    "profilePictureUrl": "https://example.com/avatar.jpg",
    "followersCount": 142,
    "followingCount": 85,
    "postsCount": 24
  }
  ```
- **Errors:**
  - `404 Not Found`: `"User not found"`.

#### `PUT /api/users/{userId}/profile`
- **Auth:** Protected (Owner Only)
- **Description:** Updates the profile of the target user. Non-owners receive `403 Forbidden`.
- **Path Parameter:** `userId` (`UUID`)
- **Request Body:**
  ```json
  {
    "displayName": "Jane D.",
    "bio": "Updated bio text",
    "profilePictureUrl": "https://example.com/new-avatar.jpg"
  }
  ```
- **Response (200 OK):** Updated `UserProfileResponse`.
- **Errors:**
  - `403 Forbidden`: `"You can only update your own profile"`.
  - `404 Not Found`: `"User not found"`.

#### `GET /api/users/{userId}/posts`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated posts authored by the specified user, ordered `createdAt DESC, id DESC`.
- **Path Parameter:** `userId` (`UUID`)
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<PostResponse>`
  ```json
  {
    "content": [
      {
        "id": "e4b52b21-4f30-4e4f-83a1-ef4b14d5e971",
        "caption": "Exploring Yosemite",
        "imageUrl": "https://images.unsplash.com/photo-1.jpg",
        "username": "jane_doe",
        "displayName": "Jane Doe",
        "createdAt": "2026-11-30T12:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true,
    "hasNext": false,
    "hasPrevious": false
  }
  ```
- **Errors:**
  - `400 Bad Request`: Invalid pagination parameters.
  - `404 Not Found`: `"User not found"`.

#### `GET /api/users/search`
- **Auth:** Protected (Bearer JWT)
- **Description:** Searches users by username case-insensitively, ordered `username ASC, id ASC`. Excludes sensitive fields.
- **Query Parameters:** `username` (string), `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<UserSearchResponse>`
  ```json
  {
    "content": [
      {
        "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
        "username": "jane_doe",
        "displayName": "Jane Doe",
        "profilePictureUrl": "https://example.com/avatar.jpg"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true,
    "hasNext": false,
    "hasPrevious": false
  }
  ```

---

### 4.4 Posts (5 Endpoints)

#### `POST /api/posts`
- **Auth:** Protected (Bearer JWT)
- **Description:** Creates a new post.
- **Request Body:**
  ```json
  {
    "caption": "Sunset over Pacific Coast",
    "imageUrl": "https://images.unsplash.com/photo-sunset.jpg"
  }
  ```
- **Response (201 Created):** `PostResponse`
- **Errors:**
  - `400 Bad Request`: `imageUrl` missing or caption exceeds 2,200 characters.

#### `GET /api/posts/me`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated posts of the logged-in user, ordered `createdAt DESC, id DESC`.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<PostResponse>`

#### `GET /api/posts/{id}`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves a single post by ID.
- **Path Parameter:** `id` (`UUID`)
- **Response (200 OK):** `PostResponse`
- **Errors:**
  - `404 Not Found`: `"Post not found"`.

#### `PUT /api/posts/{id}`
- **Auth:** Protected (Owner Only)
- **Description:** Updates caption and optionally image URL of an existing post.
- **Path Parameter:** `id` (`UUID`)
- **Request Body:**
  ```json
  {
    "caption": "Updated caption",
    "imageUrl": "https://images.unsplash.com/photo-updated.jpg"
  }
  ```
- **Response (200 OK):** `PostResponse`
- **Errors:**
  - `403 Forbidden`: `"You can only modify your own post"`.
  - `404 Not Found`: `"Post not found"`.

#### `DELETE /api/posts/{id}`
- **Auth:** Protected (Owner Only)
- **Description:** Deletes post along with cascaded comments, likes, and notifications.
- **Path Parameter:** `id` (`UUID`)
- **Response (200 OK):** Empty response.
- **Errors:**
  - `403 Forbidden`: `"You can only modify your own post"`.
  - `404 Not Found`: `"Post not found"`.

---

### 4.5 Likes (4 Endpoints)

#### `POST /api/posts/{id}/like`
- **Auth:** Protected (Bearer JWT)
- **Description:** Likes a post. Generates a notification for the author (unless self-like).
- **Response (200 OK):**
  ```json
  {
    "liked": true,
    "likeCount": 1
  }
  ```
- **Errors:**
  - `404 Not Found`: `"Post not found"`.
  - `409 Conflict`: `"You have already liked this post"`.

#### `DELETE /api/posts/{id}/like`
- **Auth:** Protected (Bearer JWT)
- **Description:** Unlikes a previously liked post.
- **Response (200 OK):**
  ```json
  {
    "liked": false,
    "likeCount": 0
  }
  ```
- **Errors:**
  - `400 Bad Request`: `"You have not liked this post"`.
  - `404 Not Found`: `"Post not found"`.

#### `POST /api/posts/{id}/unlike`
- **Auth:** Protected (Bearer JWT)
- **Description:** Alternative POST endpoint to unlike a post (friendly for firewalls/gateways that restrict DELETE with bodies).
- **Response (200 OK):** LikeStatusResponse (`liked: false`).

#### `POST /api/posts/{id}/toggle-like`
- **Auth:** Protected (Bearer JWT)
- **Description:** Idempotent single-click toggle. Likes if not liked, unlikes if already liked.
- **Response (200 OK):** LikeStatusResponse.

---

### 4.6 Comments (3 Endpoints)

#### `POST /api/posts/{postId}/comments`
- **Auth:** Protected (Bearer JWT)
- **Description:** Adds a comment to a post. Generates a notification for the author (unless self-comment).
- **Request Body:**
  ```json
  {
    "content": "Incredible shot! What camera settings did you use?"
  }
  ```
- **Response (201 Created):** `CommentResponse`
  ```json
  {
    "id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
    "content": "Incredible shot! What camera settings did you use?",
    "userId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "username": "commenter_user",
    "displayName": "Commenter",
    "postId": "e4b52b21-4f30-4e4f-83a1-ef4b14d5e971",
    "createdAt": "2026-11-30T12:00:00"
  }
  ```
- **Errors:**
  - `400 Bad Request`: Empty content or content > 500 characters.
  - `404 Not Found`: `"Post not found"`.

#### `GET /api/posts/{postId}/comments`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated comments in chronological conversation order (`createdAt ASC, id ASC`).
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<CommentResponse>`
- **Errors:**
  - `400 Bad Request`: Invalid page or size.
  - `404 Not Found`: `"Post not found"`.

#### `DELETE /api/posts/{postId}/comments/{commentId}`
- **Auth:** Protected (Owner Only)
- **Description:** Deletes a comment. Only the comment author may delete it.
- **Response (204 No Content)**
- **Errors:**
  - `403 Forbidden`: `"You are not allowed to delete this comment"`.
  - `404 Not Found`: `"Comment not found"`.

---

### 4.7 Follow System (4 Endpoints)

#### `POST /api/users/{userId}/follow`
- **Auth:** Protected (Bearer JWT)
- **Description:** Follows target user. Generates a follow notification.
- **Response (201 Created):** `FollowResponse`
- **Errors:**
  - `400 Bad Request`: Attempting to follow yourself (`"You cannot follow yourself"`).
  - `404 Not Found`: `"User not found"`.
  - `409 Conflict`: `"You already follow this user"`.

#### `DELETE /api/users/{userId}/follow`
- **Auth:** Protected (Bearer JWT)
- **Description:** Unfollows target user.
- **Response (204 No Content)**
- **Errors:**
  - `400 Bad Request`: `"You are not following this user"`.
  - `404 Not Found`: `"User not found"`.

#### `GET /api/users/{userId}/followers`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated list of users following `userId`, ordered `createdAt DESC, id DESC`.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<FollowResponse>`
- **Errors:**
  - `404 Not Found`: `"User not found"`.

#### `GET /api/users/{userId}/following`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated list of users that `userId` is following, ordered `createdAt DESC, id DESC`.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<FollowResponse>`
- **Errors:**
  - `404 Not Found`: `"User not found"`.

---

### 4.8 Notifications (4 Endpoints)

#### `GET /api/notifications`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves paginated notifications received by the logged-in user, ordered `createdAt DESC, id DESC`.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<NotificationResponse>`
  ```json
  {
    "content": [
      {
        "id": "7b8c9d0e-1f2a-3b4c-5d6e-7f8a9b0c1d2e",
        "senderId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
        "senderUsername": "actor_user",
        "senderDisplayName": "Actor User",
        "type": "LIKE",
        "postId": "e4b52b21-4f30-4e4f-83a1-ef4b14d5e971",
        "message": "actor_user liked your post",
        "read": false,
        "createdAt": "2026-11-30T12:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true,
    "hasNext": false,
    "hasPrevious": false
  }
  ```

#### `GET /api/notifications/unread`
- **Auth:** Protected (Bearer JWT)
- **Description:** Retrieves only unread notifications (`isRead == false`) for the authenticated user, paginated.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<NotificationResponse>`

#### `PUT /api/notifications/{notificationId}/read`
- **Auth:** Protected (Recipient Only)
- **Description:** Marks a single notification as read.
- **Response (200 OK):** `"Notification marked as read"`
- **Errors:**
  - `403 Forbidden`: `"You cannot modify this notification"`.
  - `404 Not Found`: `"Notification not found"`.

#### `PUT /api/notifications/read-all`
- **Auth:** Protected (Bearer JWT)
- **Description:** Marks all unread notifications for the authenticated user as read in bulk.
- **Response (200 OK):** `"All notifications marked as read"`

---

### 4.9 Activity Feed (1 Endpoint)

#### `GET /api/feed`
- **Auth:** Protected (Bearer JWT)
- **Description:** Aggregates posts from the user themselves and users they follow. Ordered `createdAt DESC, id DESC`.
- **Query Parameters:** `page` (default 0), `size` (default 20, max 100)
- **Response (200 OK):** `PagedResponse<FeedResponse>`
  ```json
  {
    "content": [
      {
        "id": "e4b52b21-4f30-4e4f-83a1-ef4b14d5e971",
        "caption": "Latest creation",
        "imageUrl": "https://img.com/feed.jpg",
        "userId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
        "username": "creator",
        "displayName": "Creator Name",
        "createdAt": "2026-11-30T12:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true,
    "hasNext": false,
    "hasPrevious": false
  }
  ```

---

## 5. Frontend Integration Best Practices

### 5.1 Infinite Scrolling Pattern (React Query / TanStack Query)

```typescript
import { useInfiniteQuery } from '@tanstack/react-query';

interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
  hasNext: boolean;
  hasPrevious: boolean;
}

export function useFeed() {
  return useInfiniteQuery({
    queryKey: ['feed'],
    queryFn: async ({ pageParam = 0 }) => {
      const response = await fetch(`/api/feed?page=${pageParam}&size=20`, {
        headers: {
          Authorization: `Bearer ${getAuthToken()}`,
        },
      });
      if (!response.ok) throw new Error('Failed to fetch feed');
      return (await response.json()) as PagedResponse<FeedItem>;
    },
    initialPageParam: 0,
    getNextPageParam: (lastPage) => (lastPage.hasNext ? lastPage.page + 1 : undefined),
  });
}
```

### 5.2 Optimistic Updates for Likes

When the user taps "Like", update the UI count immediately and rollback on failure:

```typescript
const toggleLikeMutation = useMutation({
  mutationFn: (postId: string) => api.post(`/api/posts/${postId}/toggle-like`),
  onMutate: async (postId) => {
    await queryClient.cancelQueries({ queryKey: ['post', postId] });
    const previous = queryClient.getQueryData(['post', postId]);
    queryClient.setQueryData(['post', postId], (old: any) => ({
      ...old,
      liked: !old.liked,
      likeCount: old.liked ? old.likeCount - 1 : old.likeCount + 1,
    }));
    return { previous };
  },
  onError: (err, postId, context) => {
    queryClient.setQueryData(['post', postId], context?.previous);
  },
});
```

### 5.3 Error Handling & Session Expiration

- Store tokens in memory or secure storage (never in insecure `localStorage` if sensitive).
- **Session Expiration:** A token refresh endpoint is not implemented. When a JWT expires, the client receives HTTP `401 Unauthorized`; the frontend must clear local authentication state and redirect the user to `/login` to obtain a fresh token via `POST /api/auth/login`.
- For `400 Bad Request`, extract `message` or `errors` array to show inline field validation.
