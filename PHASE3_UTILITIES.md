# Phase 3 utility port inventory

Reference: `net/augustus/utils` in `t86952356-eng/Augustus`.
Target: `net/augustusnextgen/utils` in `AugustusNextGen`.

Total reference files: **189**.
Present target counterparts: **137**.
Missing reference files: **52**.
Target utility Java files: **136** (includes support files not in the reference inventory).

Status means that the target file exists and was included in a successful build; it does **not** establish behavioral parity, client integration, or device verification.

Current BowAimbot integration note: `input/MouseInputUtil.java` is present and
is used by the v0.2.7 FCL touch-use fallback. This is an input integration
checkpoint, not a claim of device acceptance or complete Phase 3 parity.

Module integration checkpoint: `modules/combat/KillAura.java` and
`modules/combat/killaura/HysteresisRangeTracker.java` are registered through
`ClientManagers` and use the shared target/rotation infrastructure. They are
compact functional counterparts, not a claim of complete KillAura parity.

| Reference file | Status | Notes |
| --- | --- | --- |
| `ActionRateAccumulator.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `AlphanumericCharset.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `AudioClipPlayer.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `BanMessageParser.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `BoundedHistoryList.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `ByteSizeFormatter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `ChatUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.network.PacketThreadUtil, net.minecraft.util.IChatComponent; Augustus dependency: net.augustus.Augustus; External dependency: com.viaversion.viaversion.libs.mcstructs.text.TextComponent, com.viaversion.viaversion.libs.mcstructs.text.serializer.TextComponentSerializer, com.viaversion.viaversion.libs.mcstructs.text.stringformat.StringFormat ... |
| `ClientHoliday.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `EntityCollidablePredicate.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `HolidayDetector.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `IdentifiableAction.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `InventorySlotEntry.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `MinotarAvatarCache.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.client.entity.AbstractClientPlayer, net.minecraft.client.gui.ScaledResolution ...; Augustus dependency: net.augustus.ui.account.AccountEntry, net.augustus.ui.account.AccountManagerScreen |
| `MouseWheelTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `MoveUtil.java` | Present / compile-checked | Modern movement helper with real calculateMotion and player-input counterparts; rotation-manager yaw integration remains pending. |
| `MutableReference.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `OSUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `PlayerRotationHandler.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.player.EntityPlayer; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers |
| `ProtectorManager.java` | Pending | Minecraft 1.8.9 API: net.minecraft.util.ResourceLocation; Augustus dependency: net.augustus.Augustus, net.augustus.alt.AltUsernameGenerator, net.augustus.ui.account.SyllableUsernameGenerator; External dependency: org.apache.commons.io.IOUtils |
| `RadioStreamThread.java` | Pending | Augustus dependency: net.augustus.ClientManagers, net.augustus.modules.misc.ClientSettings; External dependency: javazoom.jl.player.Player |
| `RadioStreamThreadSynthetic.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `RawMouseHelper.java` | Pending | Minecraft 1.8.9 API: net.minecraft.util.MouseHelper; Augustus dependency: net.augustus.modules.misc.RawMouseInput |
| `RisePortUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.settings.KeyBinding, net.minecraft.enchantment.EnchantmentHelper, net.minecraft.init.Blocks ... |
| `ScaledMouseWheelTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `StackTraceUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `StringTransformFunction.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `StringValueSupplier.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `SystemTrayNotifier.java` | Pending | Augustus dependency: net.augustus.Augustus, net.augustus.ui.UiIconResources |
| `TextFormatUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `TickCounter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `TimeHelper.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `TuplePair.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `TupleTriple.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `UnaryFunction.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `UuidCallback.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `Vec3HistoryBuffer.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `WorldLoadWarmup.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.client.entity.AbstractClientPlayer, net.minecraft.client.entity.EntityPlayerSP ...; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.clickgui.ClickGuiScreen ...; External dependency: net.labymod.ModelData |
| `animation/AnimationUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `animation/EasingType.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `audio/ClientSounds.java` | Present / compile-checked | Modern SoundManager adaptation; runtime resolution/playback still needs device verification. |
| `audio/JavaFxAudioPlayer.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `clicker/SwingDelayPair.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/CombatOptimizationUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase, net.minecraft.util.AxisAlignedBB ... |
| `combat/CombatTargetUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/EntityTargetFilter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/EntityTargetSelector.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase, net.minecraft.entity.player.EntityPlayer; Augustus dependency: net.augustus.Augustus |
| `combat/EntityTypeUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/ProtectedPlayerCheck.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/TargetFilterPresets.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `combat/TargetSortMode.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.Entity; Augustus dependency: net.augustus.settings.EnumSettingOption |
| `file/ClientFileUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `file/ClientPaths.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `file/DirectoryWatchService.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `file/DirectoryWatcher.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `file/JarResourceListingUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `input/ClickPatternRecorder.java` | Pending | Augustus dependency: net.augustus.events.EventManager, net.augustus.events.listeners.TickListener, net.augustus.modules.modes.clicking.ClickPattern; External dependency: com.google.gson.JsonArray, com.google.gson.JsonObject, org.lwjgl.input.Mouse |
| `input/KeyboardInputUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `input/MouseInputUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `input/RawMouseInputThread.java` | Pending | Augustus dependency: net.augustus.modules.misc.RawMouseInput; External dependency: net.java.games.input.Controller, net.java.games.input.ControllerEnvironment, net.java.games.input.Mouse ... |
| `input/ToggleUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.client.gui.GuiScreen; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.events.KeyInputSource ...; External dependency: org.lwjgl.input.Keyboard, org.lwjgl.input.Mouse |
| `interfaces/MC.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `inventory/InventorySlotEntrySyntheticMarker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `inventory/InventorySlotPoint.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `inventory/NearestSlotPathSorter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/CachedSimplexNoise2D.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/CtrvKalmanFilter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/DataPoint2D.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/DefaultRandomGenerator.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/DoubleHeapSort.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/DoubleListStatistics.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/DoubleSampleWindow.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/FastTrigTable.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/HypotMath.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/IntCoordinatePair.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/IntDimensionPair.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/LinearRegressionUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/MathStatisticsUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/MutableDoubleRef.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/NumberFormatUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/RandomNumberGenerator.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/SimplexGrad3.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/SimplexGrad4.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/SimplexNoise.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/StatisticalSampleBuffer.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `math/Vec2d.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/DnsCacheFlusher.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IncolumitasIpLookup.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpApiLookupService.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpAsnInfo.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpCompanyInfo.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpLocationInfo.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpLookupProvider.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpLookupResult.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/IpLookupService.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/NetworkStatsTrafficHandler.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/PacketFlushMarker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/ProxyEntry.java` | Pending | Augustus dependency: net.augustus.proxy.ProxyProtocolType, net.augustus.settings.property.BooleanProperty, net.augustus.settings.property.IntegerProperty ...; External dependency: com.mojang.authlib.minecraft.MinecraftSessionService, com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService, io.netty.channel.Channel ... |
| `network/ServerEntityPositionTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `network/ServerPingUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `pathfinding/AStarPathFinder.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.block.BlockLadder, net.minecraft.block.BlockLiquid ...; Augustus dependency: net.augustus.Augustus, net.augustus.events.listeners.RenderListener, net.augustus.render.RenderUtil; External dependency: it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap, net.optifine.config.Config, net.optifine.shaders.Shaders ... |
| `pathfinding/PathBlockPos.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `pathfinding/PathBlockValidator.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.block.BlockCarpet, net.minecraft.block.BlockDoor ... |
| `pathfinding/PathNode.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `pathfinding/PathfinderResultRef.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `pathfinding/TimedAStarPathFinder.java` | Pending | Augustus dependency: net.augustus.Augustus |
| `player/ContainerSlotQuery.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `player/ContainerUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.util.IChatComponent, net.minecraft.client.gui.ScaledResolution, net.minecraft.client.gui.inventory.GuiChest ...; Augustus dependency: net.augustus.Augustus, net.augustus.settings.AbstractListSetting, net.augustus.settings.StringListSetting; External dependency: com.google.gson.JsonObject |
| `player/InventoryUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.block.material.MapColor, net.minecraft.block.material.Material ...; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.settings.options.InvManagerActionOption; External dependency: com.google.common.collect.Lists, it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap |
| `player/PlayerUtil.java` | Present | Minecraft 1.8.9 API: net.minecraft.util.MovingObjectPosition, net.minecraft.world.WorldSettings, net.minecraft.block.Block ...; Augustus dependency: net.augustus.events.AttackSlowdownStage, net.augustus.events.EventAttackSlowdown, net.augustus.events.EventMove ...; External dependency: de.florianmichael.dietrichevents2.StateTypes |
| `player/ScheduledSlotSwitch.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `player/SilentSlotManager.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `prediction/DoubleMatrixMath.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `prediction/KalmanFilter2D.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `random/DeterministicRandomProvider.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `random/GeneralizedNormalSampler.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `random/LinearCongruentialRandom.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `random/SecureRandomGeneratorAdapter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/BlurMode.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.shader.Framebuffer |
| `render/BlurPass.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/BlurPassDirection.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/BlurShaderRenderer.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.client.shader.Framebuffer; Augustus dependency: net.augustus.ClientManagers, net.augustus.render.FramebufferStack; External dependency: net.optifine.config.Config, org.lwjgl.opengl.Display, org.lwjgl.opengl.GL11 |
| `render/BlurShadowManager.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.client.gui.ScaledResolution; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.render.GlStateSnapshot ...; External dependency: net.optifine.config.Config, net.optifine.shaders.Shaders |
| `render/BlurShadowRenderQueue.java` | Pending | Augustus dependency: net.augustus.Augustus, net.augustus.events.EventManager, net.augustus.render.GlStateSnapshot ... |
| `render/ColorUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/Gl4esCompat.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/GlStateSaver.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.renderer.GlStateManager; External dependency: net.optifine.config.Config, net.optifine.shaders.Shaders, org.lwjgl.opengl.GL11 |
| `render/KawaseBlurPass.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.shader.Framebuffer |
| `render/RenderSystemAssetLoader.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `render/ResizableFramebuffer.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.shader.Framebuffer; Augustus dependency: net.augustus.events.EventManager, net.augustus.events.listeners.WindowResizeListener |
| `render/SeparableBlurPass.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.shader.Framebuffer |
| `render/ShaderRenderPass.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/AnglePredictionSample.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/AngleTrendRegressor.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.EntityLivingBase, net.minecraft.util.AxisAlignedBB ... |
| `rotation/AngleUnwrapper.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/BezierCurve2D.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/BezierRotationEngine.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase ...; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.events.EventMoveInput ... |
| `rotation/BezierRotationStepper.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/BoxAngleBoundsUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/CatmullRomRotationSmoother.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/DynamicAimController.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase ...; Augustus dependency: net.augustus.events.EventMoveInput, net.augustus.events.MoveInputStage |
| `rotation/DynamicAimState.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/EntityBoundsUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/FullBlockRaytraceFilter.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/HitboxAngleUtil.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/MouseDeltaInterpolator.java` | Pending | Augustus dependency: net.augustus.ClientManagers, net.augustus.events.EventMouseMove |
| `rotation/MoveFixMode.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/NoisyBoxAimTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/PredictiveAimSolver.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.EntityLivingBase, net.minecraft.util.AxisAlignedBB ...; Augustus dependency: net.augustus.ClientManagers, net.augustus.events.EventMoveInput, net.augustus.events.MoveInputStage |
| `rotation/RayCastUtil.java` | Present | Minecraft 1.8.9 API: net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase, net.minecraft.entity.item.EntityItemFrame ...; External dependency: com.google.common.base.Predicate, com.google.common.base.Predicates |
| `rotation/RayTraceUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase ...; External dependency: com.google.common.base.Predicates |
| `rotation/Rotation.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/RotationController.java` | Pending | Minecraft 1.8.9 API: net.minecraft.util.MathHelper; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.modules.Module |
| `rotation/RotationDeltaCandidate.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/RotationDeltaTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/RotationEngine.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.util.MathHelper; Augustus dependency: net.augustus.ClientManagers, net.augustus.modules.modes.killaura.unoise3.MouseSimulationDelta, net.augustus.modules.modes.killaura.unoise3.MouseSimulationStepCallback ... |
| `rotation/RotationKinematicState.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/RotationOvershootController.java` | Pending | Augustus dependency: net.augustus.modules.modes.killaura.unoise3.UNoise3SettingContext, net.augustus.settings.IntervalNoiseSetting, net.augustus.settings.NoiseLayerBuilder ... |
| `rotation/RotationParamBruteforcer.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.Minecraft, net.minecraft.util.MathHelper, net.minecraft.util.Vec3; Augustus dependency: net.augustus.Augustus, net.augustus.config.ClipboardConfigCodec, net.augustus.events.EventAIMoveSpeed ...; External dependency: com.google.gson.Gson, com.google.gson.JsonArray, com.google.gson.JsonObject ... |
| `rotation/RotationPatternData.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/RotationPatternManager.java` | Present / compile-checked | Pattern loader present; default pattern resources are absent from the checked reference tree. |
| `rotation/RotationSilenceController.java` | Pending | Augustus dependency: net.augustus.modules.modes.killaura.unoise3.UNoise3SettingContext, net.augustus.settings.RandomizedRangeSettings, net.augustus.settings.SettingVisibilityCondition ... |
| `rotation/RotationUtil.java` | Present | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase ...; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers, net.augustus.ai.AiRotationPredictor ... |
| `rotation/TargetPositionTracker.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `rotation/TargetTrajectoryPredictor.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.EntityLivingBase, net.minecraft.util.AxisAlignedBB ... |
| `rotation/YawPitchHelper.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.player.EntityPlayer; Augustus dependency: net.augustus.Augustus, net.augustus.ClientManagers |
| `shader/BackgroundShader.java` | Pending | Augustus dependency: net.augustus.Augustus; External dependency: org.apache.commons.io.IOUtils, org.lwjgl.input.Mouse |
| `shader/BackgroundShaderManager.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.state.pattern.BlockStateHelper; Augustus dependency: net.augustus.Augustus, net.augustus.config.ClientSettingsConfigFile, net.augustus.render.GpuVendorDetector ...; External dependency: org.apache.commons.io.FileUtils |
| `shader/ResourceShaderProgram.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.renderer.Tessellator, net.minecraft.client.renderer.WorldRenderer, net.minecraft.client.renderer.vertex.DefaultVertexFormats; External dependency: org.lwjgl.opengl.GL11, org.lwjgl.opengl.GL20 |
| `shader/RoundRectShader.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.renderer.GlStateManager, net.minecraft.client.renderer.Tessellator, net.minecraft.client.renderer.WorldRenderer ... |
| `shader/ShaderProgram.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.renderer.GlStateManager, net.minecraft.client.shader.Framebuffer; External dependency: it.unimi.dsi.fastutil.ints.IntArrayList, it.unimi.dsi.fastutil.ints.IntList, it.unimi.dsi.fastutil.objects.Object2IntMap ... |
| `simulation/CachedPlayerPredictionProvider.java` | Pending | Depends on another pending utility or requires API adaptation. |
| `simulation/CachedTargetPredictionProvider.java` | Pending | Depends on another pending utility or requires API adaptation. |
| `simulation/EntityMotionSnapshot.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/EntityMovementPredictor.java` | Present / compile-checked | External prediction-state port; compile-checked. Behavioral and FCL device verification remain pending. |
| `simulation/HybridKalmanPredictor.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/MovementPredictionProvider.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/PlayerInputPredictor.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/PlayerTickSnapshot.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/PositionHistoryProvider.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `simulation/ProjectileSimulator.java` | Pending | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.block.BlockLiquid, net.minecraft.block.material.Material ...; Augustus dependency: net.augustus.ClientManagers, net.augustus.modules.combat.BowAimbot, net.augustus.modules.legit.AutoRod ... |
| `simulation/SimulatedPlayerEntity.java` | Present / build-checked | Modern LocalPlayer constructor port; cloud build 51743365543 passed for v0.2.4. Constructor now explicitly requires ClientRecipeBook and Input. |
| `simulation/SimulatedTargetEntity.java` | Present / build-checked | Modern LivingEntity constructor/equipment API port; cloud build 51743365543 passed for v0.2.4. Requires explicit EntityType and Level; legacy accessors retained. |
| `simulation/TrajectoryPredictionUtil.java` | Pending | Minecraft 1.8.9 API: net.minecraft.client.entity.EntityPlayerSP, net.minecraft.entity.EntityLivingBase, net.minecraft.util.MathHelper ... |
| `target/TargetConditionOperator.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `target/TargetFilterPreset.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `target/TargetPriorityMetrics.java` | Pending | Minecraft 1.8.9 API: net.minecraft.entity.Entity, net.minecraft.entity.EntityLivingBase; Augustus dependency: net.augustus.Augustus |
| `target/TargetSortEvaluator.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `text/StringTrieNode.java` | Present / compile-checked | Target file present; included in the latest compileClientJava check. |
| `world/BlockUtil.java` | Present | Minecraft 1.8.9 API: net.minecraft.block.Block, net.minecraft.block.BlockAir, net.minecraft.block.BlockAnvil ...; Augustus dependency: net.augustus.Augustus |

## Additional support files

- `CollisionUtil.java` — supporting modern API/prediction code; not a reference-inventory entry.
- `simulation/EntityPredictionHistory.java` — supporting modern API/prediction code; not a reference-inventory entry.
- `simulation/EntityPredictionState.java` — supporting modern API/prediction code; not a reference-inventory entry.

## Verification and resource closure

- v0.2.4 tagged cloud build: GitHub Actions run `51743365543` on tag `v0.2.4`, commit `81a750e` — `./gradlew build` exited 0 with `BUILD SUCCESSFUL`.
- Sound resources: **78/78** reference OGG files are present under `src/main/resources/assets/augustus/sounds/`, including `mlg/hitmarker.ogg`.
- RenderSystem resources: **8/8** reference files are present under `src/main/resources/assets/rendersystem/`.
- Rotation patterns: `heimgesuchtes`, `legitevening`, and `noisetest2.2dr` are referenced by `RotationPatternManager`, but are absent from the checked-out and remote `b4.23.10-android` reference trees. The loader now skips absent default patterns and reports an explicit missing-resource error for direct loads; no pattern data has been invented.
- Release `v0.2.4` (`497037934`) was published from tag `v0.2.4`; no behavioral-parity claim, client run, FCL device acceptance, or Phase 3 completion is implied by this inventory.
- **Inventory note for v0.2.5**: the read-only parse before this checkpoint reported 189 documented rows, 140 present, and 49 missing (143 Java files under the utilities directory). The v0.2.4 inventory above is stale; regenerate this document only after module verification. The modern-functional BowAimbot module remains an integration/test checkpoint, not a semantic-parity claim; cloud build results and in-game/FCL results are tracked separately.

## Batch status

- Phase 2 is complete and accepted; Phase 3 remains in progress.
- The external prediction history/state/snapshot layer and the translated movement predictor are compile-checked.
- Remaining reference files and integration work are listed as pending above.

## Scaffold milestone additions (v0.3.0)

Scaffold-driven additions beyond the plain util inventory (new files, no
direct 1.8.9 counterpart name): `utils/player/PlayerInputBridge.java`,
`utils/player/ClickControl.java`, `utils/player/SafeWalkBridge.java`,
`utils/player/SprintBridge.java`, `modules/world/Scaffold.java`,
`modules/world/scaffold/*` (BlockPlacementData, ScaffoldRaycastResult,
ScaffoldPlaceCondition, BridgeClickController,
Intave14TimeBlockPlaceCheck), plus `BezierCurve2D.createBezierCurve`
(support file). These implement the reference Scaffold event behavior
(EventMoveInput/EventClick/EventSafeWalk/EventSprint/EventMotion) on the
modern LocalPlayer/Minecraft hooks.
