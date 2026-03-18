      WEEK 1: Backend Foundations

DAY 5 - validation + global error handling
 * Validation is runs in 2 possible places: controller and services. In this cases I have only done in controller
 * Simple constraints like size, regex, not null are attached to DTOs and Entities. They is evaluated in The controller when the request body is @Valid.

request ==> validation flow
1. DispatchServlet recieves the HTTP request from client/caller
2. DispatchServlet finds the correct API mapping in the Controllers
3. (HandlerAdapter) prepares arguments
4. @RequestBody uses HttpMessageConvert (default: Jackson) to deserialized JSON -> DTO
5. (Argument resolver) sees @Valid/@Validated and runs a Validator (Bean Validation) on the DTO
   6. if violations exist: Spring throws *MethodArugmentNotValidException* for @RequestBody and *ConstraintViolationException for @RequestParam
   7. in no violations: controller method executres -> service -> repo

* JSON hits DispatcherServlet 
* Spring deserializes @RequestBody to a DTO 
* @Valid triggers Bean Validation
* Violations produce MethodArgumentNotValidException 
* @ControllerAdvice maps that to a 400 with a consistent error body 
* This keeps validation at the API boundary and prevents bad data from reaching the service layer
____________

      WEEK 2: Testing + Containerization

Day 9 – Test failure analysis

- I changed the HealthService output from "OK" to "OKie".
- The service unit test failed because it asserts the expected output contract.
- This is a contract regression test: it prevents unintentional behavior changes.
- If the change is intentional, update the test first (TDD). If accidental, revert/fix code.

Day 10 -
- hello-world ran successfully
- image vs container definitions written
- completed Depth Option: A or B

Image = image is like a snapshot of the current environment. Used to spin up a container 
Container = Containers are what are created from Images. They use the Image values to spin up their environment to the same state every time 
docker run does what in one sentence = according to manual, docker run creates and runs a new container from a given image

Day 11 -
dockerized
Optional Upgrade: JRE + non-root
- built chat-app:jre
- reduced image size from 472MB to 316MB
- container runs as appuser (non-root)

Day 12 - Runtime fundamentals
- no -p: host couldn’t reach container because port wasn’t published
- used docker logs / inspect / exec successfully
- confirmed host:8080 -> container:8080 mapping works


Q: why does this fail to allow traffic: docker run --name chat-nopub -d chat-app
A: we never exposed the port. So even though port 8080 is open inside the container, it isn't exposed. In theory if we could curl from inside the app to an endpoint it would work, but external (outside container) can not reach.
NOTE: you can curl and check by SSH into it: docker exec -it chat-pub sh

to see container IP address, mapped ports section, image name/tag you can run:
docker inspect chat-pub

Day 13 – Compose
- app + postgres running via docker compose
- datasource overridden via env vars
- verified tables exist in postgres container


Day 14
1. What did Docker actually give you that running locally did not? 
   2. Docker gives me an unchangning environment. The image is immutable and will spin up the same way every time. no little hidden changes will be there. To achieve this we must packge the code to get a jar. then build the image. From there we can spin up any number of containers.
2. What broke when you introduced Compose, and why?
   3. Docker compose was a bit trickier. It has it's own internal naming of services that you can use and its own local DNS. It's sort of like spring boot MS Eureka in that aspect. You can name the apps whatever you wish. The datasource config was extracted outside to environment variables so the application.properties had to be updated. I also switched from h2 to postgres so I needed to introduce new dependency for driver and update references. There was no race between the servies because I made it explict in -depends on section. It waits for db to fully spin up before starting.
3. What do you now understand about container networking that you didn’t before?
   4. I pretty much knew all this about containers as I have experice with MS in dockr compose before moving to amazon coplit to deploy my dockerized app and db. We didn't touch on volumes yet or how this is all volatile as the image spins up new db every time. I would either need a script to insert all data every time or a persistent volume.
4. If you had to deploy this tomorrow to a VM manually (no Kubernetes), what would you now do differently?
   5. Take advantage of Docker. Download image from repo, ensure necessary ports were open on VM, spin up container, debug any issues until desired state is reached.

____________

      WEEK 3: Security + System Thinking

Day 15: 

1. What status code did you receive? 
   2. After adding spring security filter dependeny and re-running the application I get 401 Unauthorized when hitting an endpoint.
2. What authentication method is being used by default? 
   3. According to google search, spring security uses form-based auth for browser clients and HTTP Basic Auth for other types of clients by default
3. Where did the username/password come from? 
   4. username must be a spring default and the password is an autogenerated default unless you specify/override it in .properties
4. Is this setup stateful or stateless?
   5. stateless as the generated password is unique. In terms of session, I believe it is stateful as once you log in the application knows you are authenticated for further requests.

* What is a filter chain in Spring Security? 
  * Filter chain is essentially a list of steps/filters a request need to make it to before making it's way down to the serverlet to go to the controller method. This filter chain can be used for various things, but in this case it is specifically used for authorization. Is this user permitted to access this resource
* Why does your request now get intercepted?
  * My request gets intercepted because all request that are not whitelisted hit the security filter chain. 
  * CORRECTION/CLARIFICATION: All requests go through the security filter chain, even whitelisted ones. Authorization rules determine whether they proceed.
* Does your controller method even execute when you get 401?
  * No my Controller method is not executed as a step in the filter chain fails and returns the 401 for unauthorized.

Request (FLOW)
→ Servlet Container Filters
    → Spring Security FilterChainProxy
        → Security Filters (Authentication, CSRF, etc.)
            → DispatcherServlet
                → Controller

* Where is the authenticated user stored after successful login? 
  * After the user is successfully authenticated, they are stored in securityContextHolder
  * MORE PRECISE for stateful mode: Authentication (object) → SecurityContext → SecurityContextHolder → HttpSession
* What object represents authentication in Spring Security? 
  * Not sure of the name of the object, but it has 3 things: principal (ID), password (cleared out after success), authorities (what can this user do).
  * MORE PRECISE: often UsernamePasswordAuthenticationToken, which contains: principal, credentials, authorities, authenticated flag
* If we go stateless JWT, what replaces the session?
  * If we go stateless with JWT, the JWT is replacing the session. It has a TTL and roles bundled togother. You have to This JWT is essentially the session now. if a higher privelage is needed or the token expires a user may need to reAuth and get a higher token or use a refresh token.
  * CORRECTION: filter parses the JWT, validates it, recreates an Authentication object on each req. That Authentication object is placed in SecurityContextHolder for that request only. There is no HttpSession, No server-side storage, SecurityContext exists only for the life of the requets thread.
    * In stateless JWT, each req rehydrates Authentication frmo the token. The server does not store session state.

DAY 16: Stateless JWT implemented
- Login issues signed token
- Stateless session policy enforced
- Custom JwtAuthFilter reconstructs Authentication per request
- 401 vs 403 behavior confirmed
- Understood filter chain ordering

LOGIN FLOW (STATELESS)

Client → POST /auth/login
→ UsernamePasswordAuthenticationToken created
→ AuthenticationManager authenticates
→ Authentication object returned
→ JWT generated
→ JWT sent to client
(no session created)

PROTECTED REQUEST FLOW

Client → GET /tasks/1 (Authorization: Bearer <token>)
→ JwtAuthFilter extracts token
→ Token validated (signature + exp)
→ UserDetails loaded
→ Authentication object created
→ SecurityContextHolder.setAuthentication()
→ Authorization rules check roles
→ Controller executes
→ SecurityContext cleared after request

Day 17 – Authorization + Debugging Deep Dive
What I implemented:
* Added role-restricted endpoint (/admin/**)
* Configured .hasRole() / .hasAuthority() rules 
* Added second user with different authority 
* Successfully triggered real 403 (authenticated but insufficient authority)
* Added short TTL and verified expiration behavior 
* Enabled Spring Security debug logging to inspect filter flow

Issues encountered:
* 403 was being masked due to /error dispatch being secured 
* Invalid JWT was throwing 500 due to unhandled parsing exceptions 
* Confusion around ROLE_ prefix when using roles() vs authorities()
* requestMatcher ordering / pattern specificity required rethinking

What I learned:

* /error should usually be permitAll() for clean behavior
* Spring automatically prefixes roles with ROLE_
* Token parsing exceptions must be caught to avoid 500s 
* Security debugging logs are extremely helpful for filter chain visibility

Day 18 – JWT Hardening + Test Coverage
What I implemented:
* Wrapped JWT parsing in try/catch to prevent 500 errors 
* Ensured invalid token → 401 (not 500)
* Confirmed correct behavior:
  * No token → 401 
  * Invalid token → 401 
  * USER token on admin endpoint → 403 
  * ADMIN token on admin endpoint → 200 
* Added MockMvc tests to protect security behavior from regression

What I learned:

* JWT must “fail closed” (no authentication set on error)
* Filter must always call filterChain.doFilter()
* Tests are critical for security regression safety

Day 19 – JWT Stabilization (Production-Oriented)
What I implemented:
* Moved signing secret to application.properties (put in env_variable to hide it)
* Ensured tokens survive application restart 
* Confirmed consistent HMAC verification across restarts 
* Implemented structured JSON responses for:
  * 401 Unauthorized 
  * 403 Forbidden

What I learned:
* JWT is signed, not encrypted (by default)
* Stable signing secret is required for restart-safe validation

Day 20 – Authorization Strategy Decision
Architectural Decision:

Chose Option 1: Roles loaded server-side via UserDetailsService

Why:
* JWT contains only subject + timing claims 
* Authorities loaded per request from server 
* Enables immediate role changes / revocation 
* Avoids privilege persistence within token TTL

Tradeoff:
- Requires authority lookup each request 
- Can be optimized via caching later if needed

Validation:
* Changed ADMIN to USER and confirmed:
  * Authenticated endpoint → 200 
  * Admin endpoint → 403 
* Verified expired token → 401 
* Verified invalid token → 401

What I learned:
* Security design decisions require understanding tradeoffs, not just mechanics

Day 21 – Refinement
What I changed:
- made sure roles was entirely removed from JWT token. Going for server side roles
- JWT claims has: sub, issue at time, exp
- removed field injection in favor of constructor injection
- refactored package structure to move security related things under one package (filters, services)
- auth flow as comment inside jwt filter
- tested out annotation based authorization (@PreAuthorize)

What I’m unsure about:
- intricacies of annoatation based authorization

What I intentionally did NOT do:
- add annoatation based authorization to all APIs

Day 22 – Filters, Rate Limiting & Audit Review

What I changed:
- Implemented a RateLimitFilter extending OncePerRequestFilter 
- Implemented an in-memory RateLimitService with per-authentication counters 
- Implemented an AuditFilter logging username, endpoint, status code, and execution time
- Wired filters into Spring Security filter chain using addFilterBefore / addFilterAfter
- Discovered Spring Boot *auto-registers Filter beans* and adjusted understanding of filter registration 
  - Investigated why rate limiter was executing even when commented out in SecurityConfig

What I’m unsure about:
- Best practice for filter registration (servlet container vs security chain)
- Whether audit logging should capture more metadata (IP, method, requestId)

What I intentionally did NOT do:
- Did not implement refill/token-bucket logic in rate limiter 
- Did not implement idempotency yet 
- Did not refactor rate limiting to fixed window or sliding window model

What I learned:
- Spring Boot auto-registers Filter beans at the servlet level unless explicitly controlled 
- Filters can execute twice or in unexpected order if not carefully registered
- Rate limiting must be atomic and thread-safe to be meaningful (distributed systems is another beast)
- maps are per JVM and 2 request could trigger race condition (distributed systems is another beast)
- 429 is the correct status code for rate limiting. Also send how long before retry 
- Authentication objects are not safe keys for rate limiting maps. prefer the name instead if unique
- Audit filters using finally blocks capture both success and failure cases

Day 23 – Idempotency + Filter Chain Maturity

What I changed:
- Implemented IdempotencyFilter for POST endpoints using a client-provided idempotency header 
- Added in-memory cache (ConcurrentHashMap) keyed by user + URI + idempotency key 
- Introduced IdempotencyRecord (Java record) to store request hash, response body, status, and timestamp 
- Wrapped responses using ContentCachingResponseWrapper to capture and replay JSON bodies correctly 
- Ensured proper Content-Type handling so cached responses return formatted JSON 
- Integrated idempotency into existing filter chain alongside JWT, rate limiting, and audit filters 
- Verified duplicate POST calls create only one record and return identical body on replay 
- Adjusted filter ordering for deterministic execution (JWT → RateLimit → Audit → Idempotency)

What I’m unsure about:
- Optimal filter ordering relative to Spring’s internal authorization filters 
- Whether idempotent replays should consume rate limit budget (currently yes by design)
- Proper request hashing strategy (currently using placeholder approach)
- How to handle distributed idempotency (e.g., Redis vs in-memory) [this is simple example so just using in-memory]
- Long-term TTL cleanup and memory growth strategy 
- Whether audit should log cached short-circuited responses or only full executions 

What I intentionally did NOT do:
- Did not implement distributed caching (Redis or external store)
- Did not implement sliding window or token bucket logic for rate limiting 
- Did not implement request body hashing for integrity validation 
- Did not refactor existing filters into a more production-ready architecture 
- Did not over-optimize or prematurely scale beyond learning scope

Day 24 – Global Error Architecture + Contract Discipline
What I changed:
- Created a standardized ApiError record to unify all error responses across the application. 
- Implemented a centralized ApiErrorWriter component to handle error serialization and response formatting. 
- Refactored RateLimitFilter, IdempotencyFilter, and security exception handling to use ApiErrorWriter instead of manually building response maps. 
- Ensured consistent Content-Type: application/json header for all error responses. 
- Verified consistent JSON structure for 400, 401, 403, 409, 429, and 500 responses. 
- Removed duplicated JSON-building logic from multiple filters to enforce single-responsibility and cleaner architecture. 
- Confirmed that Spring Security entry points and access denied handlers now align with unified error formatting.

What I’m unsure about:
- Whether global 500 handling should live entirely in @RestControllerAdvice or partially in security exception handling. 
- Best long-term strategy for logging correlation (e.g., request IDs) within error responses.
- Optimal ordering of custom filters relative to Spring’s internal authorization filters for maximum clarity.

What I intentionally did NOT do:
- Did not implement structured error codes beyond basic string identifiers. 
- Did not introduce correlation IDs or tracing enhancements. 
- Did not refactor filters into separate configuration modules. 
- Did not introduce external monitoring or observability tooling (e.g., Micrometer, Prometheus).

Day 25 – Service-Layer Read Caching + Invalidation Discipline

What I changed:
- Implemented read caching for GET /tasks/{id} inside a filter (maybe better suited for service layer)
- Added in-memory ConcurrentHashMap-based cache keyed by taskId 
- Introduced TTL logic to expire stale cached entries 
- Added cache hit and cache miss logging for observability 
- Ensured cache invalidation logic runs appropriately after task creation 
- Avoided polluting TaskDTO with caching concerns by separating cache metadata from DTO where applicable (TTL is hidden/never logged or shown)
- Confirmed GET endpoint returns cached result when within TTL window

What I’m unsure about:
- Whether TTL duration should be endpoint-specific or globally configured 
- How cache invalidation strategy would scale in a distributed system 
- Whether write-through or write-around caching pattern would be more appropriate long term (service vs filter)
- Best practice for moving from in-memory cache to Redis or Caffeine (Caffeine could be used and let spring caching with annotation handle it)
- How to properly test cache expiration behavior without time-mocking utilities

What I intentionally did NOT do:
- Did not introduce Redis or external distributed caching
- Did not implement advanced eviction strategies (LRU, LFU, size-based limits)
- Did not refactor to Spring’s @Cacheable abstraction 
- Did not over-optimize concurrency handling 
- Did not prematurely scale caching beyond learning scope

Day 26

What I changed:
- Fully removed ReadCachingFilter and its registration from SecurityConfig 
- Enabled caching via @EnableCaching in application configuration 
- Implemented @Cacheable on TaskService.findTaskById 
- Implemented @CachePut on TaskService.createTask to keep cache consistent 
- Moved caching responsibility from HTTP filter layer to service layer 
- Verified GET endpoint now hits cache without manual wrapper logic 
- Removed manual ConcurrentHashMap cache management code 
- Confirmed no interference with JWT, rate limiting, or idempotency filters

What I’m unsure about:
- When to prefer @CacheEvict vs @CachePut in more complex update scenarios 
- How TTL configuration should be tuned per endpoint in real systems 
- When to move from in-memory cache to Redis in a production scenario 
- How cache consistency behaves under multiple application instances 
- How to properly test caching behavior in unit vs integration tests

What I intentionally did NOT do:
- Did not introduce Redis or distributed cache 
- Did not implement custom cache manager 
- Did not configure advanced eviction policies 
- Did not optimize cache size limits 
- Did not prematurely scale caching beyond current scope

Day 27 – Observability with Actuator + Request Correlation

What I changed:
- Added and configured Spring Boot Actuator endpoints for service observability 
- Exposed actuator endpoints: health, info, metrics, beans 
- Secured actuator endpoints so only /actuator/health is public; all other actuator endpoints require ADMIN authority 
- Implemented/validated request correlation via response header (request id) and included it in audit logs 
- Verified audit logging includes timing (ms) per request and captures status codes reliably

What I’m unsure about:
- Which actuator endpoints should be exposed in a real production environment vs disabled entirely (e.g., beans)
- Best practice naming for correlation id header (X-Request-Id vs X-Correlation-Id vs custom)
- Whether correlation id should be stored in MDC so all logs include it automatically 
- How to export metrics externally (Prometheus/Grafana) without exposing sensitive actuator endpoints

What I intentionally did NOT do:
- Did not add a Prometheus registry or wire metrics into Grafana dashboards 
- Did not implement MDC-based correlation across all logs (kept it scoped to audit log)
- Did not create custom Micrometer counters/timers beyond the existing request timing in the audit filter 
- Did not harden actuator exposure by environment (dev vs prod profiles)
- If you’re ready, I’ll give you Day 28 (this is where we start making your app feel like a “real service”: pagination + filtering + DTO mapping discipline + test coverage).

Day 28 – Pagination + Sorting for Collection Endpoints

What I changed:
- Added paginated GET /tasks endpoint using Spring Data Pageable 
- Returned Page<TaskDTO> directly from controller 
- Enabled sorting support through Pageable query parameters 
- Verified paging metadata was included in the response 
- Confirmed sorting worked with sort=id,desc 
- Used audit logging to observe endpoint latency and request behavior

What I’m unsure about:
- When to return Page<T> directly versus wrapping it in a custom response object 
- When a simpler List<DTO> response is more appropriate than a paginated contract 
- Whether exposing Spring’s pageable metadata directly is a good long-term API design choice 
- How pagination should be handled for large datasets in public-facing APIs

What I intentionally did NOT do:
- Did not create a custom pagination response DTO 
- Did not add filtering/search parameters beyond paging and sorting 
- Did not optimize database queries beyond Spring Data pagination support 
- Did not implement cursor-based pagination
- id not redesign audit logging format beyond current implementation

Day 30 – Filtering + Query Efficiency

What I changed:
- Added optional title-based filtering to GET /tasks endpoint 
- Implemented repository query using findByTitleContainingIgnoreCase 
- Integrated filtering with existing pagination and sorting logic 
- Supported both filtered and non-filtered requests through conditional logic 
- Verified filtering works with pagination and sorting combined

What I’m unsure about:
- How to handle multiple filters without creating many repository methods 
- Best approach for scaling filtering logic as more parameters are added 
- How complex filtering is handled in real production systems (dynamic queries vs multiple methods)
- When filtering logic should move beyond simple Spring Data method naming

What I intentionally did NOT do:
- Did not implement dynamic query building (Specifications/Criteria API)
- Did not support multiple filter fields beyond title 
- Did not optimize queries with indexes or database tuning 
- Did not validate or sanitize filter inputs beyond basic usage 
- Did not introduce advanced search techniques (full-text search, etc.)