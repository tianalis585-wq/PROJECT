const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "tianalis585@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminContext(verified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: verified,
  }).firestore();
}

function userContext(uid, email, verified = true) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: verified,
  }).firestore();
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("blacklist").doc(ALICE_UID).get());
  await assertSucceeds(unauthDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(unauthDb.collection("system_tweaks").doc("global").get());
  await assertFails(unauthDb.collection("banners").where("published", "==", true).get());
  await assertFails(unauthDb.collection("features").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      deviceModel: "Pixel 8",
      androidVersion: "14",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile & local_settings: owner CRUD succeeds, cross-user, device-lock hijack & unverified token fail", async () => {
  const aliceDb = userContext(ALICE_UID, "alice@example.com", true);
  const aliceUnverifiedDb = userContext(ALICE_UID, "alice@example.com", false);
  const bobDb = userContext(BOB_UID, "bob@example.com", true);
  const created = new Date(Date.now() - 10000);

  // Unverified token spoof must fail
  await assertFails(
    aliceUnverifiedDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Spoof Alice",
      deviceModel: "Pixel 8",
      androidVersion: "14",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Gamer",
      email: "alice@example.com",
      deviceModel: "Pixel 8 Pro",
      androidVersion: "14 (API 34)",
      lockedDeviceId: "dev_hash_alice_1",
      accountLocked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice XIT",
      bio: "Competitive gamer profile",
      customCardsJson: '[{"id":"c1","title":"Role","value":"Rusher"}]',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Zero-trust: Alice cannot overwrite already-bound lockedDeviceId from another device
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lockedDeviceId: "dev_hash_hijacker_2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Zero-trust: Alice cannot escalate accountLocked or inject javascript: avatar URL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountLocked: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarUrl: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Zero-trust: Alice cannot self-promote to premium
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "premium",
      premiumExpiresAtMs: Date.now() + 86400000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can promote Alice to premium, lock/unlock account, and reset lockedDeviceId
  const adminDb = adminContext(true);
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "premium",
      premiumExpiresAtMs: Date.now() + 30 * 86400000,
      bio: "Verified VIP Member",
      accountLocked: true,
      lockedDeviceId: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountLocked: false,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      deviceModel: "Pixel",
      androidVersion: "14",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("local_settings").doc("default").set({
      userId: ALICE_UID,
      proxyHost: "127.0.0.1",
      proxyPort: 8080,
      proxyEnabled: true,
      loadingDurationMs: 1500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("local_settings").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("local_settings").get()
  );

  // User history logs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").doc("hist_1").set({
      userId: ALICE_UID,
      actionType: "download",
      title: "Ultra Touch Pack",
      detail: "Downloaded 1.5 MB module",
      sizeBytes: 1572864,
      status: "success",
      timestampMs: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("history").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("history").get()
  );
});

test("Blacklist: member can read own entry only; verified admin manages; spoofed email denied", async () => {
  const verifiedAdminDb = adminContext(true);
  const spoofAdminDb = adminContext(false);
  const aliceDb = userContext(ALICE_UID, "alice@example.com", true);
  const bobDb = userContext(BOB_UID, "bob@example.com", true);
  const past = new Date(Date.now() - 2000);

  await assertFails(
    spoofAdminDb.collection("blacklist").doc(ALICE_UID).set({
      userId: ALICE_UID,
      blocked: true,
      reason: "Spoofed block",
      updatedBy: ADMIN_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    verifiedAdminDb.collection("blacklist").doc(ALICE_UID).set({
      userId: ALICE_UID,
      blocked: true,
      reason: "Unauthorized sharing",
      updatedBy: ADMIN_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("blacklist").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("blacklist").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("blacklist").get());

  await assertFails(
    aliceDb.collection("blacklist").doc(ALICE_UID).update({
      blocked: false,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("AppConfig, SystemTweaks, Banners, and Extended Features: server-side sync parity & admin-only writes", async () => {
  const verifiedAdminDb = adminContext(true);
  const aliceDb = userContext(ALICE_UID, "alice@example.com", true);
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    verifiedAdminDb.collection("app_config").doc("global").set({
      appTitle: "DilzzXy XIT",
      betaTag: "BETA",
      targetPackage: "com.dts.freefireth",
      targetAppName: "Free Fire",
      bgmUrl: "firestore://asset_packs/pack_bgm_1",
      bgmTitle: "Obsidian Theme",
      bgmEnabled: true,
      appLogoUrl: "firestore://asset_packs/pack_logo_1",
      controlLogoUrl: "https://example.com/ctrl_logo.png",
      accentColorKey: "violet",
      featureSectionTitle: "Menu Utama",
      launchButtonText: "Masuk Game",
      footerNote: "Update server real-time aktif.",
      bannerIntervalSec: 5,
      latestVersionCode: 2,
      latestVersionName: "2.0",
      minSupportedVersionCode: 2,
      forceUpdate: true,
      updateTitle: "Update DilzzXy XIT v2.0",
      updateMessage: "Versi lama harus diperbarui agar perubahan logo dan fitur berjalan.",
      updateUrl: "https://example.com/download/dilzzxyxit-v2.apk",
      bottomNavEnabled: true,
      navHomeLabel: "Home",
      navModulesLabel: "Modules",
      navHistoryLabel: "History",
      navProfileLabel: "Profile",
      showModulesTab: true,
      showHistoryTab: true,
      showProfileTab: true,
      modulesInfoTitle: "Info Modules",
      modulesInfoBody: "Unduh modul tambahan di sini.",
      introVideoEnabled: true,
      introVideoUrl: "firestore://asset_packs/pack_intro_1",
      introDurationSec: 4,
      updatedBy: ADMIN_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    verifiedAdminDb.collection("system_tweaks").doc("global").set({
      dpiEnabled: true,
      dpiValue: 480,
      animationScale: 0.25,
      gestureSensitivity: "fast",
      pointerSpeed: 6,
      refreshRateHz: 120,
      touchGlidePreset: "ultra_smooth",
      disableTouchDelay: true,
      gpuRenderBoost: true,
      updatedBy: ADMIN_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    verifiedAdminDb.collection("banners").doc("banner_1").set({
      title: "Obsidian Video Banner",
      imageUrl: "https://example.com/banner1.jpg",
      mediaType: "video",
      videoUrl: "https://example.com/banner1.mp4",
      orderIndex: 0,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    verifiedAdminDb.collection("banners").doc("banner_bad_media").set({
      title: "Bad Media",
      imageUrl: "https://example.com/banner1.jpg",
      mediaType: "exe",
      orderIndex: 0,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    verifiedAdminDb.collection("banners").doc("banner_bad_scheme").set({
      title: "Insecure HTTP",
      imageUrl: "http://evil.example.com/banner1.jpg",
      mediaType: "image",
      orderIndex: 0,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    verifiedAdminDb.collection("banners").doc("banner_draft").set({
      title: "Draft Banner",
      imageUrl: "https://example.com/draft.jpg",
      orderIndex: 1,
      published: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Full extended FeatureItem payload (matching ControlRepository.kt write fields)
  await assertSucceeds(
    verifiedAdminDb.collection("features").doc("feat_zip").set({
      title: "Ultra Pack Injector",
      subtitle: "Otomatis pasang com.* ke Android/data",
      iconKey: "archive",
      featureType: "fps_lock",
      actionLabel: "Download Package Files",
      assetZipUrl: "firestore://asset_packs/pack_123",
      targetSubfolder: "com.dts.freefireth",
      proxyHost: "127.0.0.1",
      proxyPort: 8080,
      orderIndex: 0,
      published: true,
      uploadMethod: "cloud_pack",
      zipSourcePath: "/sdcard/Download/DILZZXYXIT/file.zip",
      copyTargetDir: "/sdcard/Android/data",
      copyFlowMode: "auto_all",
      overwriteExisting: true,
      useShizukuCopy: true,
      autoLaunchEnabled: true,
      autoLaunchPackage: "com.dts.freefireth",
      autoLaunchDelayMs: 600,
      dpiEnabled: true,
      dpiValue: 480,
      animationScale: 0.25,
      pointerSpeed: 6,
      refreshRateHz: 120,
      touchGlidePreset: "ultra_smooth",
      loadingDurationMs: 1500,
      fpsTarget: 120,
      dnsHost: "dns.google",
      badgeLabel: "VIP",
      accentColorKey: "cyan",
      confirmBeforeRun: false,
      hapticFeedback: true,
      templateTitle: "Pilih Sensi Preset",
      templateSubtitle: "Pilih salah satu tombol pengaturan",
      templatePresetsJson: '[{"id":"opt_1","label":"Ultra Licin 120Hz","refreshRateHz":120}]',
      featureTier: "premium",
      createdAt: past,
      updatedAt: past,
    })
  );

  // ModuleItem CRUD
  await assertSucceeds(
    verifiedAdminDb.collection("modules").doc("mod_touch").set({
      title: "Ultra Glide Touch v2",
      description: "Optimasi sentuhan 120Hz",
      infoText: "Aktif otomatis saat game diluncurkan",
      category: "Sensitivitas",
      formatTag: "ZIP",
      fileSizeBytes: 1536000,
      uploadedDateText: "02 Des 2026",
      downloadUrl: "firestore://asset_packs/pack_mod_1",
      zipSourcePath: "/sdcard/Download/DILZZXYXIT/modules/mod_touch.zip",
      copyTargetDir: "/sdcard/Android/data",
      targetPackage: "com.dts.freefireth",
      tier: "free",
      dpiEnabled: true,
      dpiValue: 480,
      refreshRateHz: 120,
      animationScale: 0.25,
      pointerSpeed: 6,
      orderIndex: 0,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("modules").where("published", "==", true).get());
  await assertFails(
    aliceDb.collection("modules").doc("mod_evil").set({
      title: "Hack Module",
      formatTag: "ZIP",
      tier: "free",
      orderIndex: 0,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update of extended feature preserves createdAt
  await assertSucceeds(
    verifiedAdminDb.collection("features").doc("feat_zip").update({
      title: "Ultra Pack Injector v2",
      subtitle: "Updated description",
      iconKey: "fps",
      featureType: "system_tweak",
      actionLabel: "Download Package Files",
      assetZipUrl: "firestore://asset_packs/pack_123",
      targetSubfolder: "com.dts.freefireth",
      proxyHost: "127.0.0.1",
      proxyPort: 8080,
      orderIndex: 0,
      published: true,
      uploadMethod: "cloud_pack",
      zipSourcePath: "/sdcard/Download/DILZZXYXIT/file.zip",
      copyTargetDir: "/sdcard/Android/data",
      copyFlowMode: "auto_all",
      overwriteExisting: true,
      useShizukuCopy: true,
      autoLaunchEnabled: true,
      autoLaunchPackage: "com.dts.freefireth",
      autoLaunchDelayMs: 600,
      dpiEnabled: true,
      dpiValue: 500,
      animationScale: 0.25,
      pointerSpeed: 6,
      refreshRateHz: 120,
      touchGlidePreset: "ultra_smooth",
      loadingDurationMs: 1500,
      fpsTarget: 120,
      dnsHost: "dns.google",
      badgeLabel: "PRO",
      accentColorKey: "violet",
      confirmBeforeRun: false,
      hapticFeedback: true,
      templateTitle: "Pilih Sensi Preset",
      templateSubtitle: "Pilih salah satu tombol pengaturan",
      templatePresetsJson: '[{"id":"opt_1","label":"Ultra Licin 120Hz","refreshRateHz":120}]',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user reads global docs and published lists
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertSucceeds(aliceDb.collection("system_tweaks").doc("global").get());
  await assertSucceeds(aliceDb.collection("banners").where("published", "==", true).get());
  await assertSucceeds(aliceDb.collection("features").where("published", "==", true).get());

  // Unfiltered list & draft get denied for regular user
  await assertFails(aliceDb.collection("banners").get());
  await assertFails(aliceDb.collection("features").get());
  await assertFails(aliceDb.collection("banners").doc("banner_draft").get());

  // Regular user denied writes
  await assertFails(
    aliceDb.collection("system_tweaks").doc("global").update({
      dpiValue: 999,
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("global").update({
      targetPackage: "com.evil.app",
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("features").doc("feat_hack").set({
      title: "Hack",
      subtitle: "Test",
      iconKey: "bolt",
      featureType: "custom",
      actionLabel: "Run",
      orderIndex: 1,
      published: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("AssetPacks & chunks: admin uploads, authenticated users read/list chunks, non-admin denied", async () => {
  const verifiedAdminDb = adminContext(true);
  const aliceDb = userContext(ALICE_UID, "alice@example.com", true);
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    verifiedAdminDb.collection("asset_packs").doc("pack_demo_1").set({
      packId: "pack_demo_1",
      fileName: "file.zip",
      mimeType: "application/zip",
      totalBytes: 2048,
      chunkCount: 1,
      uploadedBy: ADMIN_UID,
      createdAt: past,
    })
  );
  await assertSucceeds(
    verifiedAdminDb.collection("asset_packs").doc("pack_demo_1").collection("chunks").doc("0").set({
      index: 0,
      dataBase64: "UEsDBBQAAAA=",
    })
  );

  await assertSucceeds(aliceDb.collection("asset_packs").doc("pack_demo_1").get());
  await assertSucceeds(aliceDb.collection("asset_packs").doc("pack_demo_1").collection("chunks").get());

  await assertFails(aliceDb.collection("asset_packs").get());
  await assertFails(
    aliceDb.collection("asset_packs").doc("pack_bad").set({
      packId: "pack_bad",
      fileName: "evil.zip",
      mimeType: "application/zip",
      totalBytes: 100,
      chunkCount: 1,
      uploadedBy: ALICE_UID,
      createdAt: past,
    })
  );
});

test("Multi-device binding quota: default 3 devices allowed, 4th denied, owner cannot wipe/escalate, admin configures", async () => {
  const aliceDb = userContext(ALICE_UID, "alice@example.com", true);
  const adminDb = adminContext(true);
  const created = new Date(Date.now() - 10000);

  // Client cannot inflate maxAllowedDevices at signup
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Multi",
      deviceModel: "Pixel",
      androidVersion: "14",
      maxAllowedDevices: 10,
      boundDeviceIds: ["dev_1"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Signup with default maxAllowedDevices = 3 and 1st device succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Multi",
      deviceModel: "Emulator",
      androidVersion: "14",
      lockedDeviceId: "dev_1",
      boundDeviceIds: ["dev_1"],
      maxAllowedDevices: 3,
      accountLocked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Device 2 & Device 3 succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: ["dev_1", "dev_2"],
      updatedAt: new Date(Date.now() - 5000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: ["dev_1", "dev_2", "dev_3"],
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Device 4 exceeds default 3-device quota -> denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: ["dev_1", "dev_2", "dev_3", "dev_4"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Owner cannot wipe existing devices to swap in dev_4
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: ["dev_1", "dev_2", "dev_4"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Owner cannot raise own maxAllowedDevices
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      maxAllowedDevices: 5,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Admin increases quota to 4 -> now Alice can bind dev_4
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      maxAllowedDevices: 4,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      boundDeviceIds: ["dev_1", "dev_2", "dev_3", "dev_4"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can reset device slots
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      lockedDeviceId: "",
      boundDeviceIds: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

