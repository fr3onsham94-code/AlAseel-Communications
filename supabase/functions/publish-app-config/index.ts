import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405, headers: corsHeaders });

  try {
    const authHeader = req.headers.get("Authorization") ?? "";
    const token = authHeader.replace(/^Bearer\s+/i, "");
    if (!token || token === authHeader) return Response.json({ error: "Authentication required" }, { status: 401, headers: corsHeaders });

    const url = Deno.env.get("SUPABASE_URL");
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    if (!url || !anonKey || !serviceKey) throw new Error("Server configuration is incomplete");

    const authClient = createClient(url, anonKey, { auth: { persistSession: false, autoRefreshToken: false } });
    const { data: { user }, error: userError } = await authClient.auth.getUser(token);
    if (userError || !user) return Response.json({ error: "Invalid session" }, { status: 401, headers: corsHeaders });
    if (user.app_metadata?.role !== "admin") return Response.json({ error: "Administrator access required" }, { status: 403, headers: corsHeaders });

    const body = await req.json();
    if (!body || typeof body.config !== "object" || body.config === null || Array.isArray(body.config)) {
      return Response.json({ error: "config must be a JSON object" }, { status: 400, headers: corsHeaders });
    }

    const admin = createClient(url, serviceKey, { auth: { persistSession: false, autoRefreshToken: false } });
    const { data: current, error: readError } = await admin.from("app_remote_config").select("version").eq("id", "main").single();
    if (readError) throw readError;
    const { data, error } = await admin.from("app_remote_config")
      .update({ config: body.config, version: Number(current.version) + 1, updated_at: new Date().toISOString() })
      .eq("id", "main")
      .select("version, updated_at")
      .single();
    if (error) throw error;

    return Response.json({ ok: true, version: data.version, updated_at: data.updated_at }, { headers: { ...corsHeaders, "Content-Type": "application/json" } });
  } catch (error) {
    console.error("publish-app-config failed", error);
    return Response.json({ error: "Unable to publish configuration" }, { status: 500, headers: corsHeaders });
  }
});