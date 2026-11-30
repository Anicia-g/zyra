package com.zyra;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.zyra.guard.TestDatabaseSafetyGuard;
import com.zyra.repository.CommentRepository;
import com.zyra.repository.FollowRepository;
import com.zyra.repository.LikeRepository;
import com.zyra.repository.NotificationRepository;
import com.zyra.repository.PostRepository;
import com.zyra.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestDatabaseSafetyGuard.class)
class ZyraBackendIntegrationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private LikeRepository likeRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private FollowRepository followRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        notificationRepository.deleteAll();
        commentRepository.deleteAll();
        likeRepository.deleteAll();
        followRepository.deleteAll();
        postRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String registerAndLogin(String username, String email, String password, String displayName) throws Exception {
        String registerJson = """
            {
                "username": "%s",
                "email": "%s",
                "password": "%s",
                "displayName": "%s"
            }
            """.formatted(username, email, password, displayName);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson))
                .andExpect(status().isCreated());

        String loginJson = """
            {
                "username": "%s",
                "password": "%s"
            }
            """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode node = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private String getUserId(String username) {
        return userRepository.findByUsername(username).orElseThrow().getId().toString();
    }

    // ==========================================
    // 1. AUTHENTICATION & SECURITY TESTS
    // ==========================================
    @Nested
    @DisplayName("Authentication and Security")
    class AuthTests {

        @Test
        @DisplayName("Register and Login successfully")
        void registerAndLoginSuccess() throws Exception {
            String token = registerAndLogin("alice", "alice@zyra.com", "password123", "Alice Doe");
            org.junit.jupiter.api.Assertions.assertNotNull(token);
        }

        @Test
        @DisplayName("Registration response never exposes passwordHash or credentials")
        void registrationResponseNeverExposesPasswordHash() throws Exception {
            String registerJson = """
                {
                    "username": "secure_user",
                    "email": "secure@zyra.com",
                    "password": "SuperSecretPassword123!",
                    "displayName": "Secure User"
                }
                """;

            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registerJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.username").value("secure_user"))
                    .andExpect(jsonPath("$.email").value("secure@zyra.com"))
                    .andExpect(jsonPath("$.displayName").value("Secure User"))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("Register duplicate username returns 409 Conflict")
        void duplicateUsernameReturns409() throws Exception {
            registerAndLogin("bob", "bob@zyra.com", "password123", "Bob Smith");

            String duplicateUsername = """
                {
                    "username": "bob",
                    "email": "different@zyra.com",
                    "password": "password123",
                    "displayName": "Bob Two"
                }
                """;

            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(duplicateUsername))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Username already exists"));
        }

        @Test
        @DisplayName("Register duplicate email returns 409 Conflict")
        void duplicateEmailReturns409() throws Exception {
            registerAndLogin("charlie", "charlie@zyra.com", "password123", "Charlie Brown");

            String duplicateEmail = """
                {
                    "username": "charlie2",
                    "email": "charlie@zyra.com",
                    "password": "password123",
                    "displayName": "Charlie Two"
                }
                """;

            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(duplicateEmail))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Email already exists"));
        }

        @Test
        @DisplayName("Register with invalid fields returns 400 Bad Request")
        void registerValidationFails() throws Exception {
            String invalidJson = """
                {
                    "username": "ab",
                    "email": "not-an-email",
                    "password": "short",
                    "displayName": ""
                }
                """;

            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Validation failed"))
                    .andExpect(jsonPath("$.errors.username").exists())
                    .andExpect(jsonPath("$.errors.email").exists())
                    .andExpect(jsonPath("$.errors.password").exists())
                    .andExpect(jsonPath("$.errors.displayName").exists());
        }

        @Test
        @DisplayName("Login with invalid credentials returns 401 Unauthorized")
        void loginInvalidCredentials() throws Exception {
            registerAndLogin("dave", "dave@zyra.com", "password123", "Dave K");

            String wrongPass = """
                {
                    "username": "dave",
                    "password": "wrongpassword"
                }
                """;

            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(wrongPass))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid username or password"));
        }

        @Test
        @DisplayName("Unauthenticated request to protected endpoint returns 401 Unauthorized")
        void unauthenticatedAccessProtectedReturns401() throws Exception {
            mockMvc.perform(get("/api/feed"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Unauthorized"));
        }

        @Test
        @DisplayName("Health endpoint is public and returns 200 OK")
        void healthCheckPublic() throws Exception {
            mockMvc.perform(get("/api/health"))
                    .andExpect(status().isOk());
        }
    }

    // ==========================================
    // 2. USER AND PROFILE TESTS
    // ==========================================
    @Nested
    @DisplayName("User and Profile")
    class UserProfileTests {

        @Test
        @DisplayName("Search users case-insensitively without exposing sensitive fields")
        void searchUsersCaseInsensitive() throws Exception {
            String token = registerAndLogin("eve_online", "eve@zyra.com", "password123", "Eve Online");
            registerAndLogin("evelyn", "evelyn@zyra.com", "password123", "Evelyn Reed");

            mockMvc.perform(get("/api/users/search")
                    .param("username", "EVE")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.content[0].email").doesNotExist());
        }

        @Test
        @DisplayName("Get user profile by userId")
        void getUserProfile() throws Exception {
            String token = registerAndLogin("frank", "frank@zyra.com", "password123", "Frank Castle");
            String userId = getUserId("frank");

            mockMvc.perform(get("/api/users/" + userId + "/profile")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(userId))
                    .andExpect(jsonPath("$.username").value("frank"))
                    .andExpect(jsonPath("$.displayName").value("Frank Castle"))
                    .andExpect(jsonPath("$.followersCount").value(0))
                    .andExpect(jsonPath("$.followingCount").value(0))
                    .andExpect(jsonPath("$.postsCount").value(0))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.email").doesNotExist());
        }

        @Test
        @DisplayName("Get non-existent user profile returns 404")
        void getNonExistentUserProfile() throws Exception {
            String token = registerAndLogin("grace", "grace@zyra.com", "password123", "Grace Hopper");

            mockMvc.perform(get("/api/users/" + UUID.randomUUID() + "/profile")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("User not found"));
        }

        @Test
        @DisplayName("Update own profile and verify changes")
        void updateOwnProfile() throws Exception {
            String token = registerAndLogin("heidi", "heidi@zyra.com", "password123", "Heidi V");
            String userId = getUserId("heidi");

            String updateJson = """
                {
                    "displayName": "Heidi Updated",
                    "bio": "New Bio Here",
                    "profilePictureUrl": "https://example.com/pic.jpg"
                }
                """;

            mockMvc.perform(put("/api/users/" + userId + "/profile")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.displayName").value("Heidi Updated"))
                    .andExpect(jsonPath("$.bio").value("New Bio Here"))
                    .andExpect(jsonPath("$.profilePictureUrl").value("https://example.com/pic.jpg"));
        }

        @Test
        @DisplayName("Update another user's profile returns 403 Forbidden")
        void updateAnotherUserProfileForbidden() throws Exception {
            registerAndLogin("ivan", "ivan@zyra.com", "password123", "Ivan Drago");
            String ivanId = getUserId("ivan");

            String judyToken = registerAndLogin("judy", "judy@zyra.com", "password123", "Judy Alvarez");

            String updateJson = """
                {
                    "displayName": "Hacked Name"
                }
                """;

            mockMvc.perform(put("/api/users/" + ivanId + "/profile")
                    .header("Authorization", "Bearer " + judyToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only update your own profile"));
        }

        @Test
        @DisplayName("Get self profile via /api/profile")
        void getSelfProfile() throws Exception {
            String token = registerAndLogin("kevin", "kevin@zyra.com", "password123", "Kevin Bacon");

            mockMvc.perform(get("/api/profile")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("kevin"))
                    .andExpect(jsonPath("$.email").value("kevin@zyra.com"))
                    .andExpect(jsonPath("$.followersCount").value(0))
                    .andExpect(jsonPath("$.followingCount").value(0))
                    .andExpect(jsonPath("$.postsCount").value(0));
        }
    }

    // ==========================================
    // 3. POST TESTS
    // ==========================================
    @Nested
    @DisplayName("Post Functionality")
    class PostTests {

        @Test
        @DisplayName("Create, get, update, and delete post")
        void postLifecycle() throws Exception {
            String token = registerAndLogin("leo", "leo@zyra.com", "password123", "Leo Messi");

            // 1. Create Post
            String createPostJson = """
                {
                    "caption": "Hello world!",
                    "imageUrl": "https://images.unsplash.com/photo-1.jpg"
                }
                """;

            MvcResult createResult = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.caption").value("Hello world!"))
                    .andExpect(jsonPath("$.imageUrl").value("https://images.unsplash.com/photo-1.jpg"))
                    .andExpect(jsonPath("$.username").value("leo"))
                    .andReturn();

            JsonNode postNode = objectMapper.readTree(createResult.getResponse().getContentAsString());
            String postId = postNode.get("id").asText();

            // 2. Get My Posts
            mockMvc.perform(get("/api/posts/me")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].id").value(postId));

            // 3. Update Post
            String updatePostJson = """
                {
                    "caption": "Updated caption",
                    "imageUrl": "https://images.unsplash.com/photo-updated.jpg"
                }
                """;

            mockMvc.perform(put("/api/posts/" + postId)
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updatePostJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.caption").value("Updated caption"))
                    .andExpect(jsonPath("$.imageUrl").value("https://images.unsplash.com/photo-updated.jpg"));

            // 4. Delete Post
            mockMvc.perform(delete("/api/posts/" + postId)
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());

            // 5. Verify Post is Deleted
            mockMvc.perform(get("/api/posts/me")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        }

        @Test
        @DisplayName("Create post without required image returns 400")
        void createPostMissingImageReturns400() throws Exception {
            String token = registerAndLogin("mario", "mario@zyra.com", "password123", "Mario Bros");

            String invalidJson = """
                {
                    "caption": "No image",
                    "imageUrl": ""
                }
                """;

            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Validation failed"));
        }

        @Test
        @DisplayName("User cannot update another user's post (403 Forbidden)")
        void updateAnotherUserPostForbidden() throws Exception {
            String user1Token = registerAndLogin("user1", "user1@zyra.com", "password123", "User One");
            String user2Token = registerAndLogin("user2", "user2@zyra.com", "password123", "User Two");

            String createPostJson = """
                {
                    "caption": "User 1 Post",
                    "imageUrl": "https://example.com/p1.jpg"
                }
                """;

            MvcResult res = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + user1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

            String updateJson = """
                {
                    "caption": "Malicious edit"
                }
                """;

            mockMvc.perform(put("/api/posts/" + postId)
                    .header("Authorization", "Bearer " + user2Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only modify your own post"));
        }

        @Test
        @DisplayName("User cannot delete another user's post (403 Forbidden)")
        void deleteAnotherUserPostForbidden() throws Exception {
            String user1Token = registerAndLogin("userA", "userA@zyra.com", "password123", "User A");
            String user2Token = registerAndLogin("userB", "userB@zyra.com", "password123", "User B");

            String createPostJson = """
                {
                    "caption": "User A Post",
                    "imageUrl": "https://example.com/pa.jpg"
                }
                """;

            MvcResult res = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + user1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

            mockMvc.perform(delete("/api/posts/" + postId)
                    .header("Authorization", "Bearer " + user2Token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only modify your own post"));
        }

        @Test
        @DisplayName("Updating or deleting non-existent post returns 404")
        void nonExistentPostReturns404() throws Exception {
            String token = registerAndLogin("user_c", "uc@zyra.com", "password123", "User C");
            UUID nonExistentId = UUID.randomUUID();

            mockMvc.perform(put("/api/posts/" + nonExistentId)
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"test\"}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Post not found"));

            mockMvc.perform(delete("/api/posts/" + nonExistentId)
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Post not found"));
        }
    }

    // ==========================================
    // 3B. POST RETRIEVAL AND PAGINATION TESTS
    // ==========================================
    @Nested
    @DisplayName("Post Retrieval and Pagination")
    class PostRetrievalAndPaginationTests {

        // --- Single Post Retrieval (1-4) ---

        @Test
        @DisplayName("Existing post returns 200 with full post details")
        void getPostByIdSuccess() throws Exception {
            String token = registerAndLogin("retrieval_user", "retrieval@zyra.com", "password123", "Retrieval User");

            String createPostJson = """
                {
                    "caption": "Single post retrieval test",
                    "imageUrl": "https://example.com/single.jpg"
                }
                """;

            MvcResult res = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

            mockMvc.perform(get("/api/posts/" + postId)
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(postId))
                    .andExpect(jsonPath("$.caption").value("Single post retrieval test"))
                    .andExpect(jsonPath("$.imageUrl").value("https://example.com/single.jpg"))
                    .andExpect(jsonPath("$.username").value("retrieval_user"))
                    .andExpect(jsonPath("$.displayName").value("Retrieval User"))
                    .andExpect(jsonPath("$.createdAt").exists())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.email").doesNotExist());
        }

        @Test
        @DisplayName("Nonexistent post returns 404")
        void getPostByIdNonExistentReturns404() throws Exception {
            String token = registerAndLogin("retrieval_user2", "retrieval2@zyra.com", "password123", "Retrieval User 2");

            mockMvc.perform(get("/api/posts/" + UUID.randomUUID())
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Post not found"));
        }

        @Test
        @DisplayName("Invalid post UUID format returns 400 Bad Request")
        void getPostByIdInvalidUuidReturns400() throws Exception {
            String token = registerAndLogin("retrieval_user3", "retrieval3@zyra.com", "password123", "Retrieval User 3");

            mockMvc.perform(get("/api/posts/not-a-valid-uuid")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Invalid parameter: id"));
        }

        @Test
        @DisplayName("Unauthenticated single post retrieval returns 401 Unauthorized")
        void getPostByIdUnauthenticatedReturns401() throws Exception {
            mockMvc.perform(get("/api/posts/" + UUID.randomUUID()))
                    .andExpect(status().isUnauthorized());
        }

        // --- User-Specific Posts (5-10) ---

        @Test
        @DisplayName("Existing user's posts are returned in paginated format")
        void getUserPostsSuccess() throws Exception {
            String token = registerAndLogin("author_user", "author@zyra.com", "password123", "Author User");
            String userId = getUserId("author_user");

            for (int i = 1; i <= 2; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Post " + i + "\",\"imageUrl\":\"https://img.com/" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(false));
        }

        @Test
        @DisplayName("User posts query excludes posts belonging to other users")
        void getUserPostsExcludesOtherUsers() throws Exception {
            String tokenA = registerAndLogin("user_alpha", "alpha@zyra.com", "password123", "Alpha");
            String tokenB = registerAndLogin("user_beta", "beta@zyra.com", "password123", "Beta");
            String userIdA = getUserId("user_alpha");

            // Alpha creates 2 posts
            for (int i = 1; i <= 2; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Alpha " + i + "\",\"imageUrl\":\"https://img.com/a" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            // Beta creates 1 post
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + tokenB)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Beta 1\",\"imageUrl\":\"https://img.com/b1.jpg\"}"))
                    .andExpect(status().isCreated());

            mockMvc.perform(get("/api/users/" + userIdA + "/posts")
                    .header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.content[0].username").value("user_alpha"))
                    .andExpect(jsonPath("$.content[1].username").value("user_alpha"));
        }

        @Test
        @DisplayName("Existing user with no posts returns 200 with empty content")
        void getUserPostsEmptyForUserWithNoPosts() throws Exception {
            String token = registerAndLogin("empty_poster", "empty@zyra.com", "password123", "Empty Poster");
            String userId = getUserId("empty_poster");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(false));
        }

        @Test
        @DisplayName("Nonexistent user returns 404 for posts query")
        void getUserPostsNonExistentUserReturns404() throws Exception {
            String token = registerAndLogin("query_user", "query@zyra.com", "password123", "Query User");

            mockMvc.perform(get("/api/users/" + UUID.randomUUID() + "/posts")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("User not found"));
        }

        @Test
        @DisplayName("Invalid user UUID format returns 400 Bad Request")
        void getUserPostsInvalidUuidReturns400() throws Exception {
            String token = registerAndLogin("query_user2", "query2@zyra.com", "password123", "Query User 2");

            mockMvc.perform(get("/api/users/not-a-valid-uuid/posts")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Invalid parameter: userId"));
        }

        @Test
        @DisplayName("Unauthenticated user posts request returns 401 Unauthorized")
        void getUserPostsUnauthenticatedReturns401() throws Exception {
            mockMvc.perform(get("/api/users/" + UUID.randomUUID() + "/posts"))
                    .andExpect(status().isUnauthorized());
        }

        // --- Pagination Mechanics (11-20) ---

        @Test
        @DisplayName("Default page and size query parameters")
        void paginationDefaultPageAndSize() throws Exception {
            String token = registerAndLogin("page_user", "page@zyra.com", "password123", "Page User");
            String userId = getUserId("page_user");

            for (int i = 1; i <= 3; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"P " + i + "\",\"imageUrl\":\"https://img.com/" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }

        @Test
        @DisplayName("Custom page and size parameters slice results correctly")
        void paginationCustomPageAndSize() throws Exception {
            String token = registerAndLogin("custom_page", "custom@zyra.com", "password123", "Custom Page");
            String userId = getUserId("custom_page");

            for (int i = 1; i <= 5; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Post " + i + "\",\"imageUrl\":\"https://img.com/" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(false))
                    .andExpect(jsonPath("$.hasNext").value(true))
                    .andExpect(jsonPath("$.hasPrevious").value(true));
        }

        @Test
        @DisplayName("Negative page index returns 400 Bad Request")
        void paginationNegativePageReturns400() throws Exception {
            String token = registerAndLogin("neg_page", "negp@zyra.com", "password123", "Neg Page");
            String userId = getUserId("neg_page");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "-1")
                    .param("size", "20")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page index must not be less than zero"));
        }

        @Test
        @DisplayName("Zero size returns 400 Bad Request")
        void paginationZeroSizeReturns400() throws Exception {
            String token = registerAndLogin("zero_size", "zerosize@zyra.com", "password123", "Zero Size");
            String userId = getUserId("zero_size");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "0")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not be less than one"));
        }

        @Test
        @DisplayName("Negative size returns 400 Bad Request")
        void paginationNegativeSizeReturns400() throws Exception {
            String token = registerAndLogin("neg_size", "negsize@zyra.com", "password123", "Neg Size");
            String userId = getUserId("neg_size");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "-5")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not be less than one"));
        }

        @Test
        @DisplayName("Size exceeding 100 returns 400 Bad Request")
        void paginationSizeExceedingMaxReturns400() throws Exception {
            String token = registerAndLogin("large_size", "large@zyra.com", "password123", "Large Size");
            String userId = getUserId("large_size");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("Maximum size of 100 is accepted")
        void paginationMaxSize100Accepted() throws Exception {
            String token = registerAndLogin("max_size", "max@zyra.com", "password123", "Max Size");
            String userId = getUserId("max_size");

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "100")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.size").value(100));
        }

        @Test
        @DisplayName("Out of range page returns empty content with correct total elements")
        void paginationOutOfRangePageReturnsEmptyContent() throws Exception {
            String token = registerAndLogin("out_range", "out@zyra.com", "password123", "Out Range");
            String userId = getUserId("out_range");

            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Sole Post\",\"imageUrl\":\"https://img.com/sole.jpg\"}"))
                    .andExpect(status().isCreated());

            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "10")
                    .param("size", "20")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.page").value(10))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(true));
        }

        @Test
        @DisplayName("Pagination metadata correctly reflects page state")
        void paginationMetadataAccurate() throws Exception {
            String token = registerAndLogin("meta_user", "meta@zyra.com", "password123", "Meta User");
            String userId = getUserId("meta_user");

            for (int i = 1; i <= 5; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Meta " + i + "\",\"imageUrl\":\"https://img.com/m" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            // Page 0 (size 2) -> first: true, last: false, hasNext: true, hasPrevious: false
            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false))
                    .andExpect(jsonPath("$.hasNext").value(true))
                    .andExpect(jsonPath("$.hasPrevious").value(false))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3));

            // Page 2 (size 2, last element) -> first: false, last: true, hasNext: false, hasPrevious: true
            mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "2")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(true));
        }

        @Test
        @DisplayName("Deterministic sorting with id tie-breaker prevents duplicates across pages")
        void paginationDeterministicSortingIdenticalTimestamps() throws Exception {
            String token = registerAndLogin("tie_user", "tie@zyra.com", "password123", "Tie User");
            String userId = getUserId("tie_user");

            for (int i = 1; i <= 4; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Tie " + i + "\",\"imageUrl\":\"https://img.com/t" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            MvcResult page0Result = mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();

            MvcResult page1Result = mockMvc.perform(get("/api/users/" + userId + "/posts")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();

            JsonNode page0Node = objectMapper.readTree(page0Result.getResponse().getContentAsString()).get("content");
            JsonNode page1Node = objectMapper.readTree(page1Result.getResponse().getContentAsString()).get("content");

            String p0_0 = page0Node.get(0).get("id").asText();
            String p0_1 = page0Node.get(1).get("id").asText();
            String p1_0 = page1Node.get(0).get("id").asText();
            String p1_1 = page1Node.get(1).get("id").asText();

            java.util.Set<String> uniqueIds = new java.util.HashSet<>(java.util.List.of(p0_0, p0_1, p1_0, p1_1));
            org.junit.jupiter.api.Assertions.assertEquals(4, uniqueIds.size(), "All 4 posts across pages must be distinct");
        }
    }

    // ==========================================
    // 4. LIKE TESTS
    // ==========================================
    @Nested
    @DisplayName("Like Functionality")
    class LikeTests {

        @Test
        @DisplayName("Like and unlike flow with duplicate checks and notifications")
        void likeUnlikeFlow() throws Exception {
            String authorToken = registerAndLogin("author1", "author1@zyra.com", "password123", "Author One");
            String likerToken = registerAndLogin("liker1", "liker1@zyra.com", "password123", "Liker One");

            // Create post by author
            String createPostJson = """
                {
                    "caption": "Author post",
                    "imageUrl": "https://example.com/post.jpg"
                }
                """;

            MvcResult postResult = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + authorToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asText();

            // 1. Liker likes the post -> 200 OK, liked=true, count=1
            mockMvc.perform(post("/api/posts/" + postId + "/like")
                    .header("Authorization", "Bearer " + likerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.liked").value(true))
                    .andExpect(jsonPath("$.likeCount").value(1));

            // Verify notification created for author
            mockMvc.perform(get("/api/notifications")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].type").value("LIKE"))
                    .andExpect(jsonPath("$.content[0].senderUsername").value("liker1"))
                    .andExpect(jsonPath("$.content[0].postId").value(postId));

            // 2. Duplicate like returns 409 Conflict
            mockMvc.perform(post("/api/posts/" + postId + "/like")
                    .header("Authorization", "Bearer " + likerToken))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("You have already liked this post"));

            // 3. Unlike post via DELETE -> 200 OK, liked=false, count=0
            mockMvc.perform(delete("/api/posts/" + postId + "/like")
                    .header("Authorization", "Bearer " + likerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.liked").value(false))
                    .andExpect(jsonPath("$.likeCount").value(0));

            // 4. Invalid unlike (not liked) returns 400 Bad Request
            mockMvc.perform(delete("/api/posts/" + postId + "/like")
                    .header("Authorization", "Bearer " + likerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("You have not liked this post"));
        }

        @Test
        @DisplayName("Self-like does not create notification")
        void selfLikeNoNotification() throws Exception {
            String token = registerAndLogin("selfliker", "self@zyra.com", "password123", "Self Liker");

            String createPostJson = """
                {
                    "caption": "Self post",
                    "imageUrl": "https://example.com/self.jpg"
                }
                """;

            MvcResult postResult = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(postResult.getResponse().getContentAsString()).get("id").asText();

            mockMvc.perform(post("/api/posts/" + postId + "/like")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.liked").value(true));

            // Notifications should be empty
            mockMvc.perform(get("/api/notifications")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        }

        @Test
        @DisplayName("Liking non-existent post returns 404")
        void likeNonExistentPostReturns404() throws Exception {
            String token = registerAndLogin("liker_x", "lx@zyra.com", "password123", "Liker X");

            mockMvc.perform(post("/api/posts/" + UUID.randomUUID() + "/like")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Post not found"));
        }
    }

    // ==========================================
    // 5. COMMENT TESTS
    // ==========================================
    @Nested
    @DisplayName("Comment Functionality")
    class CommentTests {

        @Test
        @DisplayName("Add comment, get comments, delete own comment, and notifications")
        void commentLifecycle() throws Exception {
            String authorToken = registerAndLogin("c_author", "ca@zyra.com", "password123", "Post Author");
            String commenterToken = registerAndLogin("c_user", "cu@zyra.com", "password123", "Commenter");

            String createPostJson = """
                {
                    "caption": "Discuss this!",
                    "imageUrl": "https://example.com/discuss.jpg"
                }
                """;

            MvcResult postRes = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + authorToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createPostJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asText();

            // 1. Add Comment
            String commentJson = """
                {
                    "content": "Awesome post!"
                }
                """;

            MvcResult commentRes = mockMvc.perform(post("/api/posts/" + postId + "/comments")
                    .header("Authorization", "Bearer " + commenterToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(commentJson))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.content").value("Awesome post!"))
                    .andExpect(jsonPath("$.username").value("c_user"))
                    .andReturn();

            String commentId = objectMapper.readTree(commentRes.getResponse().getContentAsString()).get("id").asText();

            // Verify notification received by author
            mockMvc.perform(get("/api/notifications")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].type").value("COMMENT"))
                    .andExpect(jsonPath("$.content[0].senderUsername").value("c_user"))
                    .andExpect(jsonPath("$.content[0].postId").value(postId));

            // 2. Get Comments
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].content").value("Awesome post!"));

            // 3. Other user attempting to delete comment -> 403 Forbidden
            mockMvc.perform(delete("/api/posts/" + postId + "/comments/" + commentId)
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You are not allowed to delete this comment"));

            // 4. Owner deletes comment -> 204 No Content
            mockMvc.perform(delete("/api/posts/" + postId + "/comments/" + commentId)
                    .header("Authorization", "Bearer " + commenterToken))
                    .andExpect(status().isNoContent());

            // 5. Verify comment deleted
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        }

        @Test
        @DisplayName("Empty comment returns 400 Bad Request")
        void emptyCommentReturns400() throws Exception {
            String token = registerAndLogin("nancy", "nancy@zyra.com", "password123", "Nancy Drew");

            String postJson = """
                {
                    "caption": "Mystery post",
                    "imageUrl": "https://example.com/mystery.jpg"
                }
                """;

            MvcResult postRes = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(postJson))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asText();

            String emptyComment = """
                {
                    "content": "   "
                }
                """;

            mockMvc.perform(post("/api/posts/" + postId + "/comments")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(emptyComment))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Validation failed"));
        }

        @Test
        @DisplayName("Deleting comment that belongs to a different post returns 400 Bad Request")
        void commentOnWrongPostReturns400() throws Exception {
            String token = registerAndLogin("author_w", "aw@zyra.com", "password123", "Author W");

            // Post 1
            MvcResult p1 = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"P1\",\"imageUrl\":\"https://img.com/p1.jpg\"}"))
                    .andExpect(status().isCreated())
                    .andReturn();
            String p1Id = objectMapper.readTree(p1.getResponse().getContentAsString()).get("id").asText();

            // Post 2
            MvcResult p2 = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"P2\",\"imageUrl\":\"https://img.com/p2.jpg\"}"))
                    .andExpect(status().isCreated())
                    .andReturn();
            String p2Id = objectMapper.readTree(p2.getResponse().getContentAsString()).get("id").asText();

            // Comment on Post 1
            MvcResult c1 = mockMvc.perform(post("/api/posts/" + p1Id + "/comments")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"content\":\"Comment on P1\"}"))
                    .andExpect(status().isCreated())
                    .andReturn();
            String c1Id = objectMapper.readTree(c1.getResponse().getContentAsString()).get("id").asText();

            // Try to delete c1 using p2's URL
            mockMvc.perform(delete("/api/posts/" + p2Id + "/comments/" + c1Id)
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Comment does not belong to this post"));
        }
    }

    // ==========================================
    // 6. FOLLOW TESTS
    // ==========================================
    @Nested
    @DisplayName("Follow Functionality")
    class FollowTests {

        @Test
        @DisplayName("Follow, duplicate follow, self-follow, unfollow, and followers/following lists")
        void followUnfollowFlow() throws Exception {
            String userAToken = registerAndLogin("user_alpha", "alpha@zyra.com", "password123", "Alpha");
            String userAId = getUserId("user_alpha");

            String userBToken = registerAndLogin("user_beta", "beta@zyra.com", "password123", "Beta");
            String userBId = getUserId("user_beta");

            // 1. Self-follow returns 400 Bad Request
            mockMvc.perform(post("/api/users/" + userAId + "/follow")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("You cannot follow yourself"));

            // 2. Alpha follows Beta -> 201 Created
            mockMvc.perform(post("/api/users/" + userBId + "/follow")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.followerUsername").value("user_alpha"))
                    .andExpect(jsonPath("$.followingUsername").value("user_beta"));

            // Verify Beta received follow notification
            mockMvc.perform(get("/api/notifications")
                    .header("Authorization", "Bearer " + userBToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].type").value("FOLLOW"))
                    .andExpect(jsonPath("$.content[0].senderUsername").value("user_alpha"));

            // 3. Duplicate follow returns 409 Conflict
            mockMvc.perform(post("/api/users/" + userBId + "/follow")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("You already follow this user"));

            // 4. Check Followers & Following lists
            mockMvc.perform(get("/api/users/" + userBId + "/followers")
                    .header("Authorization", "Bearer " + userBToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].followerUsername").value("user_alpha"));

            mockMvc.perform(get("/api/users/" + userAId + "/following")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].followingUsername").value("user_beta"));

            // 5. Unfollow -> 204 No Content
            mockMvc.perform(delete("/api/users/" + userBId + "/follow")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isNoContent());

            // 6. Invalid unfollow (not following) returns 400 Bad Request
            mockMvc.perform(delete("/api/users/" + userBId + "/follow")
                    .header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("You are not following this user"));
        }
    }

    // ==========================================
    // 7. NOTIFICATION TESTS
    // ==========================================
    @Nested
    @DisplayName("Notification Functionality")
    class NotificationTests {

        @Test
        @DisplayName("Mark single notification and all notifications as read")
        void readNotificationsFlow() throws Exception {
            String targetToken = registerAndLogin("target_user", "target@zyra.com", "password123", "Target User");
            String targetId = getUserId("target_user");

            String sender1Token = registerAndLogin("sender1", "s1@zyra.com", "password123", "Sender One");
            String sender2Token = registerAndLogin("sender2", "s2@zyra.com", "password123", "Sender Two");

            // Sender 1 follows target
            mockMvc.perform(post("/api/users/" + targetId + "/follow")
                    .header("Authorization", "Bearer " + sender1Token))
                    .andExpect(status().isCreated());

            // Sender 2 follows target
            mockMvc.perform(post("/api/users/" + targetId + "/follow")
                    .header("Authorization", "Bearer " + sender2Token))
                    .andExpect(status().isCreated());

            // Get unread notifications -> count = 2
            MvcResult notifResult = mockMvc.perform(get("/api/notifications/unread")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andReturn();

            JsonNode notifsNode = objectMapper.readTree(notifResult.getResponse().getContentAsString());
            String notif1Id = notifsNode.get("content").get(0).get("id").asText();

            // Sender 1 attempts to mark target's notification as read -> 403 Forbidden
            mockMvc.perform(put("/api/notifications/" + notif1Id + "/read")
                    .header("Authorization", "Bearer " + sender1Token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You cannot modify this notification"));

            // Target marks 1 notification as read -> 200 OK
            mockMvc.perform(put("/api/notifications/" + notif1Id + "/read")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk());

            // Unread notifications count should now be 1
            mockMvc.perform(get("/api/notifications/unread")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1));

            // Target marks all notifications as read -> 200 OK
            mockMvc.perform(put("/api/notifications/read-all")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk());

            // Unread notifications count should now be 0
            mockMvc.perform(get("/api/notifications/unread")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        }
    }

    // ==========================================
    // 8. FEED TESTS
    // ==========================================
    @Nested
    @DisplayName("Feed Functionality")
    class FeedTests {

        @Test
        @DisplayName("Feed returns own posts and followed users' posts in chronological order")
        void feedChronologicalOrder() throws Exception {
            String userToken = registerAndLogin("main_user", "main@zyra.com", "password123", "Main User");
            String friend1Token = registerAndLogin("friend1", "f1@zyra.com", "password123", "Friend 1");
            String friend2Token = registerAndLogin("friend2", "f2@zyra.com", "password123", "Friend 2");
            String strangerToken = registerAndLogin("stranger", "st@zyra.com", "password123", "Stranger");

            String friend1Id = getUserId("friend1");
            String friend2Id = getUserId("friend2");

            // Main user follows friend1 and friend2 (but not stranger)
            mockMvc.perform(post("/api/users/" + friend1Id + "/follow")
                    .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/api/users/" + friend2Id + "/follow")
                    .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isCreated());

            // Create posts:
            // 1. Friend 1 post
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + friend1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Friend 1 post\",\"imageUrl\":\"https://img.com/1.jpg\"}"))
                    .andExpect(status().isCreated());

            // 2. Main user post
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + userToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Main user post\",\"imageUrl\":\"https://img.com/2.jpg\"}"))
                    .andExpect(status().isCreated());

            // 3. Friend 2 post
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + friend2Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Friend 2 post\",\"imageUrl\":\"https://img.com/3.jpg\"}"))
                    .andExpect(status().isCreated());

            // 4. Stranger post (should NOT appear in feed)
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + strangerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Stranger post\",\"imageUrl\":\"https://img.com/4.jpg\"}"))
                    .andExpect(status().isCreated());

            // Fetch feed for main user -> length = 3
            mockMvc.perform(get("/api/feed")
                    .header("Authorization", "Bearer " + userToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(3))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.content[0].caption").value("Friend 2 post"))
                    .andExpect(jsonPath("$.content[1].caption").value("Main user post"))
                    .andExpect(jsonPath("$.content[2].caption").value("Friend 1 post"));
        }
    }

    // ==========================================
    // 9. ERROR HANDLING & TYPE MISMATCH TESTS
    // ==========================================
    @Nested
    @DisplayName("Error Handling and Type Mismatches")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Invalid UUID format in path variable returns 400 Bad Request")
        void invalidUuidReturns400() throws Exception {
            String token = registerAndLogin("uuid_user", "uuid@zyra.com", "password123", "UUID User");

            mockMvc.perform(get("/api/users/not-a-valid-uuid/profile")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Invalid parameter: userId"));
        }

        @Test
        @DisplayName("Malformed JSON request body returns 400 Bad Request")
        void malformedJsonReturns400() throws Exception {
            String token = registerAndLogin("json_user", "json@zyra.com", "password123", "JSON User");

            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{malformed json:::"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
        }
    }

    // ==========================================
    // 10. COLLECTION PAGINATION & SCALABILITY TESTS (PHASE 11B)
    // ==========================================
    @Nested
    @DisplayName("Collection Pagination and Scalability (Phase 11B)")
    class CollectionPaginationAndScalabilityTests {

        @Test
        @DisplayName("Feed pagination: navigation, boundary conditions, and parameter validation")
        void feedPaginationAndLimits() throws Exception {
            String readerToken = registerAndLogin("feed_reader", "reader@zyra.com", "password123", "Feed Reader");
            String authorToken = registerAndLogin("feed_author", "author@zyra.com", "password123", "Feed Author");
            String authorId = getUserId("feed_author");

            // Reader follows author
            mockMvc.perform(post("/api/users/" + authorId + "/follow")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isCreated());

            // Author creates 5 posts
            for (int i = 1; i <= 5; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + authorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Feed Post " + i + "\",\"imageUrl\":\"https://img.com/f" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            // Default pagination: page 0, size 20 -> all 5 posts
            mockMvc.perform(get("/api/feed")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(5))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(false));

            // Page 0, size 2 -> 2 posts, totalPages 3, first=true, last=false
            mockMvc.perform(get("/api/feed")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false))
                    .andExpect(jsonPath("$.hasNext").value(true))
                    .andExpect(jsonPath("$.hasPrevious").value(false));

            // Page 1, size 2 -> 2 posts, first=false, last=false
            mockMvc.perform(get("/api/feed")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(false))
                    .andExpect(jsonPath("$.hasNext").value(true))
                    .andExpect(jsonPath("$.hasPrevious").value(true));

            // Page 2, size 2 -> 1 post, first=false, last=true
            mockMvc.perform(get("/api/feed")
                    .param("page", "2")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(true));

            // Out-of-range page 5, size 2 -> 0 posts
            mockMvc.perform(get("/api/feed")
                    .param("page", "5")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));

            // Validation: negative page -> 400
            mockMvc.perform(get("/api/feed")
                    .param("page", "-1")
                    .param("size", "20")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page index must not be less than zero"));

            // Validation: zero size -> 400
            mockMvc.perform(get("/api/feed")
                    .param("page", "0")
                    .param("size", "0")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not be less than one"));

            // Validation: oversize > 100 -> 400
            mockMvc.perform(get("/api/feed")
                    .param("page", "0")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + readerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("My Posts pagination: deterministic sort and parameter limits")
        void myPostsPaginationAndLimits() throws Exception {
            String token = registerAndLogin("myposts_user", "myposts@zyra.com", "password123", "My Posts User");

            for (int i = 1; i <= 4; i++) {
                mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"My Post " + i + "\",\"imageUrl\":\"https://img.com/mp" + i + ".jpg\"}"))
                        .andExpect(status().isCreated());
            }

            // Page 0, size 2 -> 2 posts, newest first
            mockMvc.perform(get("/api/posts/me")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(4))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false))
                    .andExpect(jsonPath("$.content[0].caption").value("My Post 4"));

            // Page 1, size 2 -> last page
            mockMvc.perform(get("/api/posts/me")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true));

            // Negative page -> 400
            mockMvc.perform(get("/api/posts/me")
                    .param("page", "-1")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page index must not be less than zero"));

            // Oversize -> 400
            mockMvc.perform(get("/api/posts/me")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("Comments pagination: chronological conversation order and boundary handling")
        void commentsPaginationAndChronologicalOrder() throws Exception {
            String authorToken = registerAndLogin("post_owner", "owner@zyra.com", "password123", "Post Owner");
            String commenterToken = registerAndLogin("commenter_x", "cx@zyra.com", "password123", "Commenter X");

            MvcResult postRes = mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + authorToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Discussion Post\",\"imageUrl\":\"https://img.com/disc.jpg\"}"))
                    .andExpect(status().isCreated())
                    .andReturn();

            String postId = objectMapper.readTree(postRes.getResponse().getContentAsString()).get("id").asText();

            // Add 4 sequential comments
            for (int i = 1; i <= 4; i++) {
                mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + commenterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Comment " + i + "\"}"))
                        .andExpect(status().isCreated());
            }

            // Page 0, size 2 -> chronological order: Comment 1, Comment 2
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(4))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.content[0].content").value("Comment 1"))
                    .andExpect(jsonPath("$.content[1].content").value("Comment 2"));

            // Page 1, size 2 -> Comment 3, Comment 4
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.content[0].content").value("Comment 3"))
                    .andExpect(jsonPath("$.content[1].content").value("Comment 4"))
                    .andExpect(jsonPath("$.last").value(true));

            // Out-of-range page -> empty content
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .param("page", "10")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));

            // Non-existent post -> 404
            mockMvc.perform(get("/api/posts/" + UUID.randomUUID() + "/comments")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Post not found"));

            // Invalid size -> 400
            mockMvc.perform(get("/api/posts/" + postId + "/comments")
                    .param("size", "0")
                    .header("Authorization", "Bearer " + authorToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not be less than one"));
        }

        @Test
        @DisplayName("Followers and Following pagination: boundaries and 404 for missing target")
        void followersAndFollowingPagination() throws Exception {
            String leaderToken = registerAndLogin("leader_u", "leader@zyra.com", "password123", "Leader");
            String leaderId = getUserId("leader_u");

            // 3 followers follow leader
            for (int i = 1; i <= 3; i++) {
                String fToken = registerAndLogin("follower_" + i, "f" + i + "@zyra.com", "password123", "Follower " + i);
                mockMvc.perform(post("/api/users/" + leaderId + "/follow")
                        .header("Authorization", "Bearer " + fToken))
                        .andExpect(status().isCreated());
            }

            // Get followers: page 0, size 2 -> 2 followers, totalPages 2
            mockMvc.perform(get("/api/users/" + leaderId + "/followers")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false));

            // Get followers: page 1, size 2 -> 1 follower, last=true
            mockMvc.perform(get("/api/users/" + leaderId + "/followers")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true));

            // Get following: follower_1 follows leader
            String follower1Id = getUserId("follower_1");
            mockMvc.perform(get("/api/users/" + follower1Id + "/following")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.content[0].followingUsername").value("leader_u"));

            // Non-existent user followers -> 404
            mockMvc.perform(get("/api/users/" + UUID.randomUUID() + "/followers")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("User not found"));

            // Non-existent user following -> 404
            mockMvc.perform(get("/api/users/" + UUID.randomUUID() + "/following")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("User not found"));

            // Oversize size > 100 -> 400
            mockMvc.perform(get("/api/users/" + leaderId + "/followers")
                    .param("size", "105")
                    .header("Authorization", "Bearer " + leaderToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("Notifications pagination: all and unread endpoints with boundaries")
        void notificationsPaginationAndLimits() throws Exception {
            String targetToken = registerAndLogin("notif_target_u", "target_n@zyra.com", "password123", "Target N");
            String targetId = getUserId("notif_target_u");

            // 3 actors follow target -> 3 FOLLOW notifications
            for (int i = 1; i <= 3; i++) {
                String actorToken = registerAndLogin("actor_n" + i, "actor" + i + "@zyra.com", "password123", "Actor " + i);
                mockMvc.perform(post("/api/users/" + targetId + "/follow")
                        .header("Authorization", "Bearer " + actorToken))
                        .andExpect(status().isCreated());
            }

            // GET /api/notifications: page 0, size 2 -> 2 items, total 3
            mockMvc.perform(get("/api/notifications")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false));

            // GET /api/notifications/unread: page 0, size 2 -> 2 items, total 3
            mockMvc.perform(get("/api/notifications/unread")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2));

            // Negative page index -> 400
            mockMvc.perform(get("/api/notifications")
                    .param("page", "-2")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page index must not be less than zero"));

            // Oversize on unread -> 400
            mockMvc.perform(get("/api/notifications/unread")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + targetToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("User search pagination: alphabetical sorting and empty query handling")
        void userSearchPaginationAndAlphaOrder() throws Exception {
            String token = registerAndLogin("query_caller", "caller@zyra.com", "password123", "Caller");

            registerAndLogin("search_charlie", "sc@zyra.com", "password123", "Charlie");
            registerAndLogin("search_alice", "sa@zyra.com", "password123", "Alice");
            registerAndLogin("search_bob", "sb@zyra.com", "password123", "Bob");

            // Page 0, size 2 -> sorted alphabetically: alice, bob
            mockMvc.perform(get("/api/users/search")
                    .param("username", "search_")
                    .param("page", "0")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2))
                    .andExpect(jsonPath("$.content[0].username").value("search_alice"))
                    .andExpect(jsonPath("$.content[1].username").value("search_bob"));

            // Page 1, size 2 -> charlie
            mockMvc.perform(get("/api/users/search")
                    .param("username", "search_")
                    .param("page", "1")
                    .param("size", "2")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].username").value("search_charlie"))
                    .andExpect(jsonPath("$.last").value(true));

            // Empty query -> empty page
            mockMvc.perform(get("/api/users/search")
                    .param("username", "")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0))
                    .andExpect(jsonPath("$.totalElements").value(0));

            // Oversize -> 400
            mockMvc.perform(get("/api/users/search")
                    .param("username", "search_")
                    .param("size", "101")
                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page size must not exceed 100"));
        }

        @Test
        @DisplayName("Profile architecture consolidation: privacy boundaries and social metrics")
        void profileConsolidationAndPrivacy() throws Exception {
            String ownerToken = registerAndLogin("priv_owner", "priv_owner@zyra.com", "password123", "Private Owner");
            String ownerId = getUserId("priv_owner");

            String viewerToken = registerAndLogin("priv_viewer", "viewer@zyra.com", "password123", "Viewer");

            // Owner creates a post
            mockMvc.perform(post("/api/posts")
                    .header("Authorization", "Bearer " + ownerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"caption\":\"Owner post\",\"imageUrl\":\"https://img.com/op.jpg\"}"))
                    .andExpect(status().isCreated());

            // Viewer follows owner
            mockMvc.perform(post("/api/users/" + ownerId + "/follow")
                    .header("Authorization", "Bearer " + viewerToken))
                    .andExpect(status().isCreated());

            // 1. GET /api/profile (self / private profile)
            mockMvc.perform(get("/api/profile")
                    .header("Authorization", "Bearer " + ownerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("priv_owner"))
                    .andExpect(jsonPath("$.email").value("priv_owner@zyra.com"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.createdAt").exists())
                    .andExpect(jsonPath("$.postsCount").value(1))
                    .andExpect(jsonPath("$.followersCount").value(1))
                    .andExpect(jsonPath("$.followingCount").value(0));

            // 2. GET /api/users/{userId}/profile (public profile)
            mockMvc.perform(get("/api/users/" + ownerId + "/profile")
                    .header("Authorization", "Bearer " + viewerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("priv_owner"))
                    .andExpect(jsonPath("$.displayName").value("Private Owner"))
                    .andExpect(jsonPath("$.postsCount").value(1))
                    .andExpect(jsonPath("$.followersCount").value(1))
                    .andExpect(jsonPath("$.followingCount").value(0))
                    // Sensitive fields strictly excluded
                    .andExpect(jsonPath("$.email").doesNotExist())
                    .andExpect(jsonPath("$.status").doesNotExist())
                    .andExpect(jsonPath("$.passwordHash").doesNotExist())
                    .andExpect(jsonPath("$.password").doesNotExist());

            // 3. PUT /api/users/{userId}/profile (owner update) -> 200 OK
            String updateJson = """
                {
                    "displayName": "Updated Owner Name",
                    "bio": "Updated bio text"
                }
                """;
            mockMvc.perform(put("/api/users/" + ownerId + "/profile")
                    .header("Authorization", "Bearer " + ownerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.displayName").value("Updated Owner Name"))
                    .andExpect(jsonPath("$.bio").value("Updated bio text"));

            // 4. PUT /api/users/{userId}/profile (non-owner update) -> 403 Forbidden
            mockMvc.perform(put("/api/users/" + ownerId + "/profile")
                    .header("Authorization", "Bearer " + viewerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(updateJson))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only update your own profile"));
        }
    }
}
