"""Bytecode edits for screens, lists and start-up: work repeated on every use, and extras the owner gave up.

Same format as SITES in clean_apk.py. Edits of a method already listed there run after the ones it has.
"""
GET_CTX = "7100{Lcom/whatsapp/yo/yo;->getCtx()}0000"
GET_JID = "7110{Labu9aleh/mas/utils/ContactHelper;->getJID(Lcom/whatsapp/infra/core/jid/Jid;)}"
YO, CHAT, F2 = "Lcom/whatsapp/yo/yo;", "Lcom/whatsapp/yo/Conversation;", "Lcom/whatsapp/yo/f2;"
MENU = "message bomb menu the owner does not use, built on every chat"
EFFECTS = "falling and tap emoji effects: a hidden view redrawn every 50 ms, kept in memory after its screen closes"
NETWORK = "HTTP client and image loader built at every start for the theme store"
NATIVE_ID = "chat id read through native code; ContactHelper.getJID does the same in Java"
UI_SITES = {
    # The field paints its hint itself, and the mod gave that paint the colour of typed text: Look.MUTED instead.
    ("LX/1jZ;", "onMeasure", "("): [
        (0x13, "6e10d70905000a007110593b00000a00", "1400858585ff" + "0000" * 5, "placeholder looked like typed text")],
    (CHAT, "initConversationMods", "("): [
        (0x0D, "7110d5470000", "00" * 6, MENU),
        (0x10, "71108d130000", "00" * 6, EFFECTS)],
    (YO, "applyFinalMods", "("): [(0x0B, "71108d130000", "00" * 6, EFFECTS)],
    # Jumps to the connectivity setup that follows. Picasso.get builds its own client on first use.
    ("Lcom/whatsapp/youbasha/app;", "initApp", "("): [
        (0x63, "2200ee0d22024b0e7010135f020071003f5600000c036e10311903000c036e201d5f32006e201e5f12001a015d626e201e5f12006e10285f02000c01"
               "7020275d1000220196101502a00081227040246901322200b9107010a96a00002202d40c7010a95602006e20ab6a20000c006e20af6a10000c00"
               "6e10ae6a00000c00690051232200680b71003f5600000c0170203d4e10002201670b6202512370203a4e21006e20414e10000c006e103f4e0000"
               "0c007110704e00002805",
         "2861" + "0000" * 92, NETWORK)],
    # PicassoProvider.a stays empty in this app, so get() takes the context from the mod.
    ("Lcom/squareup/picasso/Picasso;", "get", "("): [(0x0B, "62015a1f38010e00", GET_CTX + "0c01", NETWORK)],
    # The settings screen closed the app when the client was missing; it never uses it.
    ("Lcom/whatsapp/youbasha/ui/YoSettings/AllSettings;", "onCreate", "("): [(0x2F, "39080500", "28050000", NETWORK)],
    ("Lcom/whatsapp/youbasha/ui/themeserver/OnThemesActivity;", "d", "("): [
        (0x2B, "7100ae560000", "7100{Lcom/whatsapp/youbasha/task/YTranslate;->getTranslation_Y_client()}0000", NETWORK)],
    # The bar is painted once by pagerWANavBk2. Its layout listener now serves only the optional glass bar, which
    # depends on measured sizes; pagerTabBk2 had no caller in any DEX and holds the test.
    ("Lcom/whatsapp/yo/pagerWANavBk$1;", "onGlobalLayout", "("): [
        (0x02, "7110f4570000", "7110{Lcom/whatsapp/youbasha/others;->pagerTabBk2(Landroid/view/View;)}0000", "bottom bar repainted on every layout pass")],
    ("Lcom/whatsapp/youbasha/others;", "pagerTabBk2", "("): [
        (0x00, "390203000e001a006c297110425500000a0138010a0071103f5500000c006e20773b0200280871002e5600000a006e20783b02000e00",
         '38020d00' '1a00{idx:"ad_glass_nav"}' "7110{Lcom/whatsapp/yo/shp;->getBoolean(Ljava/lang/String;)}0000" "0a00" "38000500"
         "7110{Lcom/whatsapp/youbasha/getGlass;->applyFloatingGlassNav(Landroid/view/View;)}0200" "0e00" + "0000" * 13,
         "bottom bar repainted on every layout pass")],
    # onViewAdded already resets a row that comes back while the list is still.
    ("Lcom/whatsapp/ui/wds/components/list/WDSList;", "onViewRemoved", "("): [
        (0x03, "7110c3a80100", "00" * 6, "eight properties reset by native code for each row leaving the chat list")],
    ("LX/0Id;", "onStart", "("): [
        (0x40, "7110aea80500", "00" * 6, "asks for a method that does not exist each time a screen opens")],
    ("Lcom/whatsapp/yo/shp;", "setFingerprintEnabled", "("): [
        (0x08, "7210ad190200", "7210{Landroid/content/SharedPreferences$Editor;->apply()}0200", "disk write that blocks the screen")],
    # Same test (trimmed text is empty) without copying the message on each key.
    ("Lrc/whatsapp/conversation/translateWatcher;", "afterTextChanged", "("): [
        (0x02, "6e10ac5e05000c006e10015f00000c006e10e85e00000a0039000900",
         "7110{Landroid/text/TextUtils;->getTrimmedLength(Ljava/lang/CharSequence;)}05000a0038001100" + "0000" * 8,
         "whole message copied twice on each key")],
    # The database serves only "blue ticks after reply", and both switches of that option restart the app.
    (YO, "yo", "("): [
        (0x6D, "0000" * 18,
         '1a00{idx:"yoBlueOnReply"}' "7110{Lcom/whatsapp/yo/shp;->getBooleanPriv(Ljava/lang/String;)}0000" "0a00" "38000c00"
         + GET_CTX + "0c00" "7110{Lcom/whatsapp/yo/a;->d(Landroid/content/Context;)}0000" "0c00" "69004623",
         "database opened at start for an option that is off"),
        (0xB2, "71003f5600000c007110925200000c0069004623", "0000" * 10, "database opened at start for an option that is off")],
    # The failure handler loses only its printStackTrace.
    (CHAT, "pNotifi2", "("): [
        (0x04, "71109c5301000c017110e15a01000a0039000b007110015601000a013801030028031201280212113801" "04001a02000011020d016e10545f01001102",
         GET_JID + "01000c017110e15a01000a0039001300" + "0000" * 8 +
         "7110015601000a0039000500" "1102" "0d011102" "1a0200001102", NATIVE_ID)],
}
for owner, method, params, unit, register in (
        (YO, "H3P", "(LX/0CL;)Z", 0x00, "0300"), (YO, "H3G", "(LX/0CL;)Z", 0x00, "0100"), (YO, "H3T", "(LX/0CL;)Z", 0x00, "0000"),
        (YO, "H3T", "(LX/0CL;Landroid", 0x0A, "0100"), (YO, "H3T", "(LX/17O;)Z", 0x04, "0000"),
        (YO, "H3T", "(Lcom/whatsapp/infra/core/jid/Jid;)Z", 0x00, "0000"), (YO, "yoHideReceipt", "(", 0x0A, "0000"),
        (CHAT, "pNotifi1", "(", 0x04, "0100"), (CHAT, "m", "()V", 0x06, "0000"), (F2, "autoReplyHandler", "(", 0x16, "0000"),
        (F2, "unreadCh", "(", 0x02, "0000"), (F2, "CGUnread", "(", 0x02, "0000")):
    UI_SITES[(owner, method, params)] = [(unit, "71109c53" + register, GET_JID + register, NATIVE_ID)]
