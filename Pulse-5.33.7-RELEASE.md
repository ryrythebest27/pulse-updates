# Pulse 5.33.7 — Clips

Record Minecraft gameplay, edit it in the phone, and choose a saved MP4 on TikTok's normal upload page.

## Record and edit

- Open **Phone → Clips**, choose a 15, 30, 60 or 120 second limit, then press Record. A three-second countdown gives you time to return to gameplay. Press **F10** to stop early. Change that key, the recording limit, or game audio in the **Clips** card.
- Recordings use only Minecraft's primary rendered game view, downscaled to fit 1280×720, with a target of 30 frames per second. Busy machines may drop frames while retaining the correct recording duration. The recorder does not render another world or reload terrain.
- Game audio uses Windows process-specific loopback for this Minecraft process. Microphone and other desktop applications are excluded. If the audio API is unavailable, Pulse saves a silent video and reports that result.
- Menus and the phone hold the last captured gameplay frame, so text entered there is not recorded. Ordinary gameplay HUD and chat messages can still appear. Changing window dimensions or leaving the world finishes the current recording.
- Select a clip to preview real decoded frames, scrub or play the timeline, move trim handles, and choose Original, 9:16 Crop, or 9:16 Fit. Preview playback is silent; audio is retained in the recording and exported MP4.
- Export creates another MP4 and keeps the original. Vertical exports are 720×1280. Edits and the local library save automatically. Re-export replaces that clip's previous saved export; Delete asks before removing the source and its saved export.

## TikTok website

**More → Upload a clip** opens TikTok's official upload page in the full website view. Use its video selection button, then choose an original recording or edited export in Pulse's native picker. Selecting **Select & send** gives that one file to TikTok; its website may begin uploading immediately. Review the video and press TikTok's Post button yourself.

The picker shows only the current Minecraft account's Pulse recordings. It cannot browse other folders. Cancel sends no file. Upload selections expire after two minutes and are invalidated on navigation or closing the app. User-clicked official TikTok popup links open in the same phone view; unrelated or unsolicited windows stay blocked.

Profiles, comments, likes, saves, reposts, sounds and messages use TikTok's own website controls where available. Availability depends on TikTok, the signed-in account and its normal age restrictions. Pulse does not implement private TikTok APIs or supply the mobile app's recording effects, Shop or other app-exclusive screens.

## Files and compatibility

Recording currently requires **Windows x64** with its standard Media Foundation components. Other Pulse features remain available on unsupported systems. Pulse bundles a small source-built encoder; no encoder download or separate recording program is required.

Clips live in `config/pulse-clips/<Minecraft UUID>/` inside the Minecraft profile. They are separate from game-progress export codes, automatic updates and the phone's game saves. Back up this folder to move recordings between computers.

The release preserves the existing games, saves, voice features and signed update trust key. The complete pack contains the client mods and optional Paper plugins; client-only recording and TikTok upload selection do not require a server plugin.

## Validation

25,372 model, persistence, compatibility and policy checks; 247 actual video bridge/IPC checks; 85 native Minecraft/SDK checks; 210 updater checks. Headless checks ran against classes verified identical to the final JAR. The final JAR passed the Sodium recording/editor/picker run, and both exact helpers passed their independent runtime checks. Game-only audio produced verified H.264/AAC with a controlled Java-process tone. Signed-in TikTok actions and real posting were not exercised.

Microsoft Defender found no threats in exact copies of the JAR and both helpers, with remediation disabled. This is a scan result, not an absolute safety guarantee.
