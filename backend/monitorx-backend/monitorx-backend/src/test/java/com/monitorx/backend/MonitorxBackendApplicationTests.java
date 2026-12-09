package com.monitorx.backend;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import org.springframework.test.web.servlet.MvcResult;
import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MonitorxBackendApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    private String uniqueEmail() {
        return "monitorx_test_" + UUID.randomUUID() + "@example.com";
    }

    private String registerRequest(String email) {
        return """
                {
                    "fullName": "MonitorX Test User",
                    "email": "%s",
                    "password": "Test@12345"
                }
                """.formatted(email);
    }

    // TEST 1: Successful Registration

    @Test
    void registerUserSuccessfully() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerRequest(email)))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.fullName").value("MonitorX Test User"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.message").value("Registration successful!"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    // TEST 2: Duplicate Email

    @Test
    void registerDuplicateEmailShouldReturn409() throws Exception {

        String email = uniqueEmail();

        String request = registerRequest(email);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    // TEST 3: Successful Login

    @Test
    void loginUserSuccessfully() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerRequest(email)))
                .andExpect(status().isCreated());

        String loginRequest = """
                {
                    "email": "%s",
                    "password": "Test@12345"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginRequest))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.message").value("Login successful!"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    // TEST 4: Wrong Password

    @Test
    void loginWithWrongPasswordShouldReturn401() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerRequest(email)))
                .andExpect(status().isCreated());

        String loginRequest = """
                {
                    "email": "%s",
                    "password": "WrongPassword123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginRequest))

                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    // TEST 5: Invalid Registration Request

    @Test
    void invalidRegistrationShouldReturn400() throws Exception {

        String invalidRequest = """
                {
                    "fullName": "",
                    "email": "invalid-email",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
    

    // BASELINE TEST

    @Test
    void contextLoads() {
    }
    
 // TEST 7: Complete End-to-End Flow
 // Registration → Login → Add API → Fetch API

 @Test
 void completeUserToApiFlowTest() throws Exception {

     // STEP 1: Register User

     String email = uniqueEmail();

     mockMvc.perform(post("/api/auth/register")
             .contentType(MediaType.APPLICATION_JSON)
             .content(registerRequest(email)))
             .andExpect(status().isCreated());

     // STEP 2: Login User

     String loginRequest = """
             {
                 "email": "%s",
                 "password": "Test@12345"
             }
             """.formatted(email);

     MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
             .contentType(MediaType.APPLICATION_JSON)
             .content(loginRequest))
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.token").isNotEmpty())
             .andReturn();

     String token = JsonPath.read(
             loginResult.getResponse().getContentAsString(),
             "$.token"
     );

     // STEP 3: Add Monitored API

     String apiName = "E2E Test API";

     String apiRequest = """
             {
                 "name": "%s",
                 "url": "https://jsonplaceholder.typicode.com/posts/1",
                 "method": "GET"
             }
             """.formatted(apiName);

     MvcResult addApiResult = mockMvc.perform(post("/api/monitored")
             .header("Authorization", "Bearer " + token)
             .contentType(MediaType.APPLICATION_JSON)
             .content(apiRequest))
             .andExpect(status().isCreated())
             .andExpect(jsonPath("$.name").value(apiName))
             .andExpect(jsonPath("$.method").value("GET"))
             .andReturn();

     Number apiIdValue = JsonPath.read(
    	        addApiResult.getResponse().getContentAsString(),
    	        "$.id"
    	);

    	Long apiId = apiIdValue.longValue();

     // STEP 4: Fetch Added API

     mockMvc.perform(get("/api/monitored/" + apiId)
             .header("Authorization", "Bearer " + token))
             .andExpect(status().isOk())
             .andExpect(jsonPath("$.id").value(apiId))
             .andExpect(jsonPath("$.name").value(apiName))
             .andExpect(jsonPath("$.method").value("GET"));

 }
 
//TEST 8: Multi-user API Isolation
//User B should not access User A's API

@Test
void userShouldNotAccessAnotherUsersApi() throws Exception {

  // STEP 1: Register User A
  String emailA = uniqueEmail();

  mockMvc.perform(post("/api/auth/register")
          .contentType(MediaType.APPLICATION_JSON)
          .content(registerRequest(emailA)))
          .andExpect(status().isCreated());

  // STEP 2: Register User B
  String emailB = uniqueEmail();

  mockMvc.perform(post("/api/auth/register")
          .contentType(MediaType.APPLICATION_JSON)
          .content(registerRequest(emailB)))
          .andExpect(status().isCreated());

  // STEP 3: Login User A
  String loginA = """
          {
              "email": "%s",
              "password": "Test@12345"
          }
          """.formatted(emailA);

  MvcResult loginResultA = mockMvc.perform(post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginA))
          .andExpect(status().isOk())
          .andReturn();

  String tokenA = JsonPath.read(
          loginResultA.getResponse().getContentAsString(),
          "$.token");

  // STEP 4: Login User B
  String loginB = """
          {
              "email": "%s",
              "password": "Test@12345"
          }
          """.formatted(emailB);

  MvcResult loginResultB = mockMvc.perform(post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginB))
          .andExpect(status().isOk())
          .andReturn();

  String tokenB = JsonPath.read(
          loginResultB.getResponse().getContentAsString(),
          "$.token");

  // STEP 5: User A creates an API
  String apiRequest = """
          {
              "name": "User A Private API",
              "url": "https://jsonplaceholder.typicode.com/posts/1",
              "method": "GET"
          }
          """;

  MvcResult addApiResult = mockMvc.perform(post("/api/monitored")
          .header("Authorization", "Bearer " + tokenA)
          .contentType(MediaType.APPLICATION_JSON)
          .content(apiRequest))
          .andExpect(status().isCreated())
          .andReturn();

  Number apiIdValue = JsonPath.read(
          addApiResult.getResponse().getContentAsString(),
          "$.id");

  Long apiId = apiIdValue.longValue();

  // STEP 6: User A accesses own API - should PASS
  mockMvc.perform(get("/api/monitored/" + apiId)
          .header("Authorization", "Bearer " + tokenA))
          .andExpect(status().isOk());

  // STEP 7: User B tries to access User A's API - should FAIL
  mockMvc.perform(get("/api/monitored/" + apiId)
          .header("Authorization", "Bearer " + tokenB))
          .andExpect(status().isNotFound());
}

//TEST 9: Multi-user Consumer Isolation

@Test
void userShouldNotAccessAnotherUsersConsumer() throws Exception {

 // Register User A
 String emailA = uniqueEmail();

 mockMvc.perform(post("/api/auth/register")
         .contentType(MediaType.APPLICATION_JSON)
         .content(registerRequest(emailA)))
         .andExpect(status().isCreated());

 // Register User B
 String emailB = uniqueEmail();

 mockMvc.perform(post("/api/auth/register")
         .contentType(MediaType.APPLICATION_JSON)
         .content(registerRequest(emailB)))
         .andExpect(status().isCreated());

 // Login User A
 String loginA = """
         {
             "email": "%s",
             "password": "Test@12345"
         }
         """.formatted(emailA);

 MvcResult loginResultA = mockMvc.perform(post("/api/auth/login")
         .contentType(MediaType.APPLICATION_JSON)
         .content(loginA))
         .andExpect(status().isOk())
         .andReturn();

 String tokenA = JsonPath.read(
         loginResultA.getResponse().getContentAsString(),
         "$.token");

 // Login User B
 String loginB = """
         {
             "email": "%s",
             "password": "Test@12345"
         }
         """.formatted(emailB);

 MvcResult loginResultB = mockMvc.perform(post("/api/auth/login")
         .contentType(MediaType.APPLICATION_JSON)
         .content(loginB))
         .andExpect(status().isOk())
         .andReturn();

 String tokenB = JsonPath.read(
         loginResultB.getResponse().getContentAsString(),
         "$.token");

 // User A creates Consumer
 String consumerRequest = """
         {
             "applicationName": "User A Private Consumer",
             "ownerTeam": "Backend Team",
             "contactEmail": "backend@example.com",
             "description": "Private consumer application"
         }
         """;

 MvcResult consumerResult = mockMvc.perform(post("/api/consumers")
         .header("Authorization", "Bearer " + tokenA)
         .contentType(MediaType.APPLICATION_JSON)
         .content(consumerRequest))
         .andExpect(status().isCreated())
         .andReturn();

 Number consumerIdValue = JsonPath.read(
         consumerResult.getResponse().getContentAsString(),
         "$.id");

 Long consumerId = consumerIdValue.longValue();

 // User A accesses own Consumer - PASS
 mockMvc.perform(get("/api/consumers/" + consumerId)
         .header("Authorization", "Bearer " + tokenA))
         .andExpect(status().isOk());

 // User B tries to access User A's Consumer - FAIL
 mockMvc.perform(get("/api/consumers/" + consumerId)
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isNotFound());

 // User B should not see User A's Consumer in list
 mockMvc.perform(get("/api/consumers")
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isOk())
         .andExpect(jsonPath("$").isEmpty());
}

//TEST 10: Multi-user Dependency Isolation

@Test
void userShouldNotAccessAnotherUsersDependency() throws Exception {

 // Register User A
 String emailA = uniqueEmail();

 mockMvc.perform(post("/api/auth/register")
         .contentType(MediaType.APPLICATION_JSON)
         .content(registerRequest(emailA)))
         .andExpect(status().isCreated());

 // Register User B
 String emailB = uniqueEmail();

 mockMvc.perform(post("/api/auth/register")
         .contentType(MediaType.APPLICATION_JSON)
         .content(registerRequest(emailB)))
         .andExpect(status().isCreated());

 // Login User A
 String loginA = """
         {
             "email": "%s",
             "password": "Test@12345"
         }
         """.formatted(emailA);

 MvcResult loginResultA = mockMvc.perform(post("/api/auth/login")
         .contentType(MediaType.APPLICATION_JSON)
         .content(loginA))
         .andExpect(status().isOk())
         .andReturn();

 String tokenA = JsonPath.read(
         loginResultA.getResponse().getContentAsString(), "$.token");

 // Login User B
 String loginB = """
         {
             "email": "%s",
             "password": "Test@12345"
         }
         """.formatted(emailB);

 MvcResult loginResultB = mockMvc.perform(post("/api/auth/login")
         .contentType(MediaType.APPLICATION_JSON)
         .content(loginB))
         .andExpect(status().isOk())
         .andReturn();

 String tokenB = JsonPath.read(
         loginResultB.getResponse().getContentAsString(), "$.token");

 // User A creates API
 String apiRequest = """
         {
             "name": "User A Dependency API",
             "url": "https://jsonplaceholder.typicode.com/posts/1",
             "method": "GET"
         }
         """;

 MvcResult apiResult = mockMvc.perform(post("/api/monitored")
         .header("Authorization", "Bearer " + tokenA)
         .contentType(MediaType.APPLICATION_JSON)
         .content(apiRequest))
         .andExpect(status().isCreated())
         .andReturn();

 Number apiIdValue = JsonPath.read(
         apiResult.getResponse().getContentAsString(), "$.id");

 Long apiId = apiIdValue.longValue();

 // User A creates Consumer
 String consumerRequest = """
         {
             "applicationName": "User A Dependency Consumer",
             "ownerTeam": "Backend Team",
             "contactEmail": "backend@example.com",
             "description": "Dependency isolation test"
         }
         """;

 MvcResult consumerResult = mockMvc.perform(post("/api/consumers")
         .header("Authorization", "Bearer " + tokenA)
         .contentType(MediaType.APPLICATION_JSON)
         .content(consumerRequest))
         .andExpect(status().isCreated())
         .andReturn();

 Number consumerIdValue = JsonPath.read(
         consumerResult.getResponse().getContentAsString(), "$.id");

 Long consumerId = consumerIdValue.longValue();

 // User A creates Dependency
 String dependencyRequest = """
         {
             "consumerApplicationId": %d,
             "monitoredApiId": %d,
             "criticality": "HIGH",
             "consumedFields": "id,title,body"
         }
         """.formatted(consumerId, apiId);

 MvcResult dependencyResult = mockMvc.perform(post("/api/dependencies")
         .header("Authorization", "Bearer " + tokenA)
         .contentType(MediaType.APPLICATION_JSON)
         .content(dependencyRequest))
         .andExpect(status().isCreated())
         .andReturn();

 Number dependencyIdValue = JsonPath.read(
         dependencyResult.getResponse().getContentAsString(), "$.id");

 Long dependencyId = dependencyIdValue.longValue();

 // User A can access own dependency
 mockMvc.perform(get("/api/dependencies")
         .header("Authorization", "Bearer " + tokenA))
         .andExpect(status().isOk())
         .andExpect(jsonPath("$[0].id").value(dependencyId));

 // User B should not see User A's dependency
 mockMvc.perform(get("/api/dependencies")
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isOk())
         .andExpect(jsonPath("$").isEmpty());

 // User B should not access User A's API dependencies
 mockMvc.perform(get("/api/dependencies/api/" + apiId)
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isNotFound());

 // User B should not access User A's Consumer dependencies
 mockMvc.perform(get("/api/dependencies/consumer/" + consumerId)
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isNotFound());

 // User B should not delete User A's dependency
 mockMvc.perform(delete("/api/dependencies/" + dependencyId)
         .header("Authorization", "Bearer " + tokenB))
         .andExpect(status().isNotFound());

 // User A's dependency should still exist
 mockMvc.perform(get("/api/dependencies")
         .header("Authorization", "Bearer " + tokenA))
         .andExpect(status().isOk())
         .andExpect(jsonPath("$[0].id").value(dependencyId));
}
}