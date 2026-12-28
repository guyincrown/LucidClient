#define DISCORDPP_IMPLEMENTATION
#include <discordpp.h>
#include <jni.h>
#include <memory>
#include <string>

static std::shared_ptr<discordpp::Client> client;
static uint64_t appId, started;
static std::string status = "Discord not connected", token, details = "In the launcher", state = "Getting ready", image;

static std::string str(JNIEnv* e, jstring s) {
    const char* c = e->GetStringUTFChars(s, nullptr); std::string r(c); e->ReleaseStringUTFChars(s, c); return r;
}
static void push() {
    if (!client || client->GetStatus() != discordpp::Client::Status::Ready) return;
    discordpp::Activity a;
    a.SetType(discordpp::ActivityTypes::Playing);
    a.SetDetails(details); a.SetState(state);
    discordpp::ActivityAssets as; as.SetLargeImage(image); as.SetLargeText("Lucid Client"); a.SetAssets(as);
    discordpp::ActivityTimestamps t; t.SetStart(started); a.SetTimestamps(t);
    client->UpdateRichPresence(a, [](discordpp::ClientResult r) {
        status = r.Successful() ? "Discord presence live" : "Presence failed: " + r.Error();
    });
}
static void connect() {
    client->UpdateToken(discordpp::AuthorizationTokenType::Bearer, token, [](discordpp::ClientResult r) {
        if (r.Successful()) client->Connect(); else { token.clear(); status = "Login expired, connect again"; }
    });
}
#define JNI(ret, name) extern "C" JNIEXPORT ret JNICALL Java_com_guyincrown_lucid_Rpc_##name

JNI(void, init)(JNIEnv* e, jobject, jlong id, jlong now, jstring saved) {
    if (client) return;
    appId = id; started = now; token = str(e, saved);
    client = std::make_shared<discordpp::Client>();
    client->SetApplicationId(appId);
    client->SetStatusChangedCallback([](discordpp::Client::Status s, discordpp::Client::Error, int32_t) {
        if (s == discordpp::Client::Status::Ready) { status = "Discord connected"; push(); }
    });
    if (!token.empty()) connect();
}
JNI(void, login)(JNIEnv*, jobject) {
    auto v = client->CreateAuthorizationCodeVerifier();
    discordpp::AuthorizationArgs args;
    args.SetClientId(appId);
    args.SetScopes(discordpp::Client::GetDefaultPresenceScopes());
    args.SetCodeChallenge(v.Challenge());
    status = "Waiting for Discord";
    client->Authorize(args, [v](discordpp::ClientResult r, std::string code, std::string uri) {
        if (!r.Successful()) { status = "Login failed: " + r.Error(); return; }
        client->GetToken(appId, code, v.Verifier(), uri,
            [](discordpp::ClientResult r2, std::string access, std::string, discordpp::AuthorizationTokenType, int32_t, std::string) {
                if (!r2.Successful()) { status = "Token failed: " + r2.Error(); return; }
                token = access; connect();
            });
    });
}
JNI(void, set)(JNIEnv* e, jobject, jstring d, jstring s, jstring img) {
    details = str(e, d); state = str(e, s); image = str(e, img); push();
}
JNI(jstring, tick)(JNIEnv* e, jobject) { discordpp::RunCallbacks(); return e->NewStringUTF(status.c_str()); }
JNI(jstring, token)(JNIEnv* e, jobject) { return e->NewStringUTF(token.c_str()); }
