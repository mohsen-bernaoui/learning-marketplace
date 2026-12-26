// Creates the sample courses as the demo instructor, through the same API anyone uses.
const KEYCLOAK = "http://keycloak:8080/realms/learning/protocol/openid-connect/token";
const CATALOG = "http://catalog:8080";

const COURSES = [
  ["Spring Security from the ground up", "Filters, tokens and method rules, built up one request at a time.", 2900,
    ["How a request travels the filter chain", "Checking a JWT", "Roles and ownership"]],
  ["Docker for Java developers", "From a first Dockerfile to a Compose file your team can run.", 1900,
    ["Images and layers", "Multi-stage builds", "Compose and health checks"]],
  ["Git, the parts that matter", "Branches, rebasing and getting out of trouble without panic.", 0,
    ["What a commit is", "Rebase without fear"]],
  ["RxJS in Angular", "Search boxes, race conditions and the operators that settle them.", 2400,
    ["Streams over callbacks", "switchMap and friends", "Errors that do not kill the stream"]],
];

const token = await fetch(KEYCLOAK, {
  method: "POST",
  body: new URLSearchParams({ grant_type: "password", client_id: "demo-seed", username: "tarek", password: "Demo-pass-2026" }),
}).then((r) => r.json()).then((r) => r.access_token);

async function call(method, path, body) {
  const response = await fetch(CATALOG + path, {
    method,
    headers: { authorization: `Bearer ${token}`, "content-type": "application/json" },
    body: body && JSON.stringify(body),
  });
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status}`);
  return response.json();
}

if ((await call("GET", "/courses/mine")).length === 0) {
  for (const [title, summary, priceCents, lessons] of COURSES) {
    const { id } = await call("POST", "/courses", { title, summary, priceCents });
    for (const lesson of lessons) {
      await call("POST", `/courses/${id}/lessons`, {
        title: lesson,
        content: `This is sample text for "${lesson}". A real course would put the lesson here.`,
      });
    }
    await call("PUT", `/courses/${id}/publish`);
  }
}
console.log("Sample courses are ready");
