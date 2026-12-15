// notify-claim: Database Webhook (INSERT en claim_events o staff_alerts) → FCM HTTP v1.
// Sin lógica de negocio: los destinatarios y los datos salen de push_targets_for_event/alert, y la
// app arma el texto. Borra los tokens que FCM rechaza.
import { createClient } from "jsr:@supabase/supabase-js@2";

const db = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
const account = JSON.parse(Deno.env.get("FCM_SERVICE_ACCOUNT")!);

const b64url = (data: string | Uint8Array) =>
  btoa(typeof data === "string" ? data : String.fromCharCode(...data))
    .replace(/=+$/, "").replace(/\+/g, "-").replace(/\//g, "_");

async function accessToken(): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const claims = { iss: account.client_email, scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: account.token_uri, iat: now, exp: now + 3600 };
  const unsigned = `${b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }))}.${b64url(JSON.stringify(claims))}`;
  const pem = account.private_key.replace(/-----[^-]+-----|\s/g, "");
  const key = await crypto.subtle.importKey("pkcs8", Uint8Array.from(atob(pem), (c) => c.charCodeAt(0)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const signature = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned)));
  const res = await fetch(account.token_uri, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: `${unsigned}.${b64url(signature)}` }),
  });
  return (await res.json()).access_token;
}

Deno.serve(async (req) => {
  const { type, table, record } = await req.json();
  if (type !== "INSERT" || !["claim_events", "staff_alerts"].includes(table)) return new Response("ignorado");

  const fn = table === "claim_events" ? "push_targets_for_event" : "push_targets_for_alert";
  const { data: targets, error } = await db.rpc(fn, table === "claim_events" ? { p_event_id: record.id } : { p_alert_id: record.id });
  if (error) return new Response(error.message, { status: 500 });
  if (!targets?.length) return new Response("sin destinatarios");

  const token = await accessToken();
  const invalid: string[] = [];
  await Promise.all(targets.map(async ({ token: device, ...fields }: Record<string, string | null>) => {
    // Mensaje solo de datos: la app arma el texto y elige el canal. FCM exige valores string.
    const data = Object.fromEntries(Object.entries({ source: table, ...fields }).filter(([, v]) => v != null).map(([k, v]) => [k, String(v)]));
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${account.project_id}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify({ message: { token: device, data, android: { priority: "HIGH" } } }),
    });
    if (res.status === 404 || (res.status === 400 && (await res.text()).includes("registration token"))) invalid.push(device!);
  }));
  if (invalid.length) await db.from("device_tokens").delete().in("token", invalid);
  return new Response(`enviados ${targets.length - invalid.length}, inválidos ${invalid.length}`);
});
