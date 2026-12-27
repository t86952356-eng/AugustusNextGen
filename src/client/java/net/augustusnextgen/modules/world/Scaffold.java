package net.augustusnextgen.modules.world;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.clickgui.newgui.NewGuiScreen;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.world.scaffold.BlockPlacementData;
import net.augustusnextgen.modules.world.scaffold.BridgeClickController;
import net.augustusnextgen.modules.world.scaffold.Intave14TimeBlockPlaceCheck;
import net.augustusnextgen.modules.world.scaffold.ScaffoldPlaceCondition;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.ColorSetting;
import net.augustusnextgen.settings.DoubleValue;
import net.augustusnextgen.settings.RangeSetting;
import net.augustusnextgen.settings.RandomizedRangeSettings;
import net.augustusnextgen.settings.SettingGroup;
import net.augustusnextgen.settings.StringValue;
import net.augustusnextgen.utils.TickCounter;
import net.augustusnextgen.utils.TimeHelper;
import net.augustusnextgen.utils.math.DefaultRandomGenerator;
import net.augustusnextgen.utils.math.MathStatisticsUtil;
import net.augustusnextgen.utils.player.ClickControl;
import net.augustusnextgen.utils.player.PlayerInputBridge;
import net.augustusnextgen.utils.player.PlayerUtil;
import net.augustusnextgen.utils.player.SafeWalkBridge;
import net.augustusnextgen.utils.player.SprintBridge;
import net.augustusnextgen.utils.rotation.BezierCurve2D;
import net.augustusnextgen.utils.rotation.BezierRotationStepper;
import net.augustusnextgen.utils.rotation.MoveFixMode;
import net.augustusnextgen.utils.rotation.RayCastUtil;
import net.augustusnextgen.utils.rotation.Rotation;
import net.augustusnextgen.utils.rotation.RotationController;
import net.augustusnextgen.utils.rotation.RotationKinematicState;
import net.augustusnextgen.utils.rotation.RotationUtil;
import net.augustusnextgen.utils.world.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Augustus 1.8.9 {@code modules/world/Scaffold} — the bridging
 * scaffold module, adapted to the AugustusNextGen architecture.
 *
 * Architecture mapping (reference → this port):
 * - 16 legacy events collapse into three hooks: {@link #onTick()} runs the
 *   early-tick bookkeeping (block search + rotation request + input/sprint/
 *   safewalk bridges, replacing EventUpdate/EarlyTick/MoveInput/Sprint/
 *   SafeWalk/Motion), {@link #onRotationApplied()} runs the click gating and
 *   placement (replacing EventClick + the objectMouseOver override), and the
 *   per-tick movement tweaks (EventMoveEntity's motion multipliers) are
 *   applied directly to the delta movement;
 * - the placement itself calls vanilla {@code MultiPlayerGameMode.useItemOn}
 *   (the modern onPlayerRightClick), with vanilla clicks suppressed by
 *   ClickControl while the module owns the interaction;
 * - rotations request through the shared RotationController with the
 *   reference priority -1 and the module's MoveFix settings, and apply the
 *   reference GCD grid math through RotationUtil.
 *
 * Deferred subsystems (settings present, mechanism deferred — documented):
 * - Timer/TimerDrop/TimerSpeed: needs a DeltaTracker$Timer mixin to change
 *   the modern client tick rate; no public timerSpeed equivalent exists;
 * - JumpSprint omni-directional jump boost: modern vanilla jumpFromGround
 *   boosts only along the yaw axis; replicating the reference's ±45/±180
 *   boost directions needs a LivingEntity.jumpFromGround mixin;
 * - HideSneakAnimation (eye-height override) and the ESP/world render pass;
 * - the silent-slot packet path uses a real carried-item swap (the original
 *   C09 sync inside PlayerControllerMP), which the modern game performs
 *   through ensureHasSentCarriedItem when the selected slot changes.
 */
public class Scaffold extends Module {
   // ------------------------------------------------------------------
   // Settings groups
   // ------------------------------------------------------------------
   private final SettingGroup rotations;
   private final SettingGroup rotationSpeed;
   private final SettingGroup blockClutchRotationSpeed;
   private final SettingGroup rotationRandomization;
   private final SettingGroup staticPitchSettings;
   private final SettingGroup strafeSettings;
   private final SettingGroup clicking;
   private final SettingGroup movement;
   private final SettingGroup sneaking;
   private final SettingGroup fastBridging;
   private final SettingGroup moonWalking;
   private final SettingGroup sameYBlockGroup;
   private final SettingGroup sameYGroup;
   private final SettingGroup safeWalkGroup;
   private final SettingGroup jumpGroup;
   private final SettingGroup timeGroup;
   private final SettingGroup motionMultiplier;
   private final SettingGroup miscellaneous;
   private final SettingGroup visuals;

   // ------------------------------------------------------------------
   // Settings (names, defaults, ranges and order ported 1:1 from the
   // reference constructor)
   // ------------------------------------------------------------------
   private final BooleanValue modeNew;
   private final DoubleValue aimSpeed;
   private final RandomizedRangeSettings yawSpeed;
   private final RandomizedRangeSettings pitchSpeed;
   private final RandomizedRangeSettings yawAcceleration;
   private final RandomizedRangeSettings pitchAcceleration;
   private final BooleanValue customBlockClutchRotationSpeeds;
   private final BooleanValue blockClutchModeNew;
   private final DoubleValue blockClutchAimSpeed;
   private final RandomizedRangeSettings blockClutchYawSpeed;
   private final RandomizedRangeSettings blockClutchPitchSpeed;
   private final RandomizedRangeSettings blockClutchYawAcceleration;
   private final RandomizedRangeSettings blockClutchPitchAcceleration;
   private final RandomizedRangeSettings keepRotationsAfterModuleDisable;
   private final BooleanValue randomizePitch;
   private final DoubleValue randomizePitchChanceWhileYawRotation;
   private final DoubleValue randomizePitchChanceOnBlock;
   private final DoubleValue randomizePitchChanceInAir;
   private final BooleanValue otherPitchRandomization;
   private final RandomizedRangeSettings randomizePitchVal;
   private final RandomizedRangeSettings randomizePitchInterval;
   private final BooleanValue randomizeYaw;
   private final DoubleValue randomizeYawChanceWhilePitchRotation;
   private final DoubleValue randomizeYawChanceOnBlock;
   private final DoubleValue randomizeYawChanceOnAir;
   private final BooleanValue otherYawRandomization;
   private final RandomizedRangeSettings randomizeYawVal;
   private final RandomizedRangeSettings randomizeYawInterval;
   private final BooleanValue staticPitchBool;
   private final BooleanValue staticPitchAtJump;
   private final BooleanValue staticPitchRandomizeOnlyAtStart;
   private final BooleanValue ignoreStaticPitchForBlockClutches;
   private final RandomizedRangeSettings staticPitch;
   private final BooleanValue staticPitchBoolDiagonal;
   private final BooleanValue staticPitchAtJumpDiagonal;
   private final BooleanValue staticPitchRandomizeOnlyAtStartDiagonal;
   private final BooleanValue ignoreStaticPitchForBlockClutchesDiagonal;
   private final RandomizedRangeSettings staticPitchDiagonal;
   private final BooleanValue minimalMouseMovement;
   private final BooleanValue reduceYawRotation;
   private final BooleanValue strictYaw;
   private final RandomizedRangeSettings strictYawIncorrectFactor;
   private final RandomizedRangeSettings startDelayAfterDirectionChange;
   private final BooleanValue ignoreStartDelayAfterDirectionChangeAtBlockClutch;
   private final BooleanValue changeDirectionOnlyIfBlockUnderYou;
   private final BooleanValue rotateWithMovement;
   public final BooleanValue rotateWithMovementOnlyOrthogonal;
   public final BooleanValue improve;
   public final BooleanValue improveOnlyAtClutch;
   public final BooleanValue extraBlockSearch;
   public final BooleanValue extraBlockSearchOnlyAtClutch;
   public final BooleanValue strafe;
   public final BooleanValue strafeOnlyWhileJump;
   public final RandomizedRangeSettings strafeDegree;
   public final RandomizedRangeSettings strafeWidth;
   public final BooleanValue correctRotationWhileBuilding;
   public final BooleanValue correctStrafeWithKeyBinds;
   private final BooleanValue correctStrafeWithKeyBindsCage;
   private final RandomizedRangeSettings correctStrafeWithKeyBindsWidth;
   private final RandomizedRangeSettings correctStrafeWithKeyBindsDuration;
   public final RandomizedRangeSettings correctStrafeWithKeyBindsMiddle;
   public final RangeSetting correctStrafeWithKeyBindsMiddleExclusion;
   public final RandomizedRangeSettings correctStrafeWithKeyBindsDelayToRecalculateMiddle;
   public final BooleanValue startAtEdge;
   public final RandomizedRangeSettings startAtEdgeDelay;
   public final BooleanValue ignoreStartAtEdgeAtBlockClutch;
   public final BooleanValue edgeRotateCheck;
   public final BooleanValue edgePlaceCheck;
   private final StringValue flickMode;
   private final BooleanValue flickUserStrafeSettingForForwardLooking;
   public final BooleanValue otherRotation;
   public final BooleanValue recycleRotation;
   public final BooleanValue intave;
   public final BooleanValue intaveSafe;
   public final BooleanValue intaveFast;
   public final StringValue pitchSelection;
   public final DoubleValue maxPitchCorrection;
   public final DoubleValue maxPitchCorrectionAtBlockClutch;
   public final BooleanValue expand;
   public final DoubleValue expandLength;
   public final BooleanValue noSwing;
   public final BooleanValue serverSideNoSwing;
   public final RandomizedRangeSettings cps;
   private final StringValue dcpsMode;
   public final RandomizedRangeSettings dcps;
   public final BooleanValue forcePlaceIfYouWouldFallDown;
   public final BooleanValue alwaysPlaceWhenPossible;
   private final BooleanValue clickPause;
   private final BooleanValue delayClick;
   public final BooleanValue oneClick;
   public final BooleanValue stopClickingAtSneaking;
   public final DoubleValue maxYawRotationDeltaToPlaceBlocks;
   public final DoubleValue maxPitchRotationDeltaToPlaceBlocks;
   public final DoubleValue maxYawRotationDeltaToPlaceBlocksAtBlockClutch;
   public final DoubleValue maxPitchRotationDeltaToPlaceBlocksAtBlockClutch;
   public final BooleanValue removeSneakStop;
   public final BooleanValue sneak;
   public final BooleanValue timeJumpForOneStackForward;
   public final BooleanValue oneStackForward;
   public final RangeSetting minOffGroundSneakTickForward;
   public final RangeSetting maxOffGroundSneakTickForward;
   public final BooleanValue oneStackDiagonal;
   public final RangeSetting minOffGroundSneakTickDiagonal;
   public final RangeSetting maxOffGroundSneakTickDiagonal;
   public final RandomizedRangeSettings sneakTicks;
   public final RangeSetting startSneakDistToBlock;
   public final RangeSetting sneakBlocksForward;
   public final RangeSetting sneakBlocksDiagonal;
   public final DoubleValue sneakSlowDown;
   public final BooleanValue earlySneakCalculation;
   public final BooleanValue earlySneakCalculationOnlyAtSpeedEffect;
   public final StringValue adhsMode;
   public StringValue moveFix;
   public final BooleanValue moveFixIntave;
   public final StringValue mode;
   public final BooleanValue jumpSprint;
   public final BooleanValue hover;
   public final BooleanValue stopAtStart;
   public final BooleanValue safeWalkNoBlocks;
   public final BooleanValue sneakNoBlocks;
   public final BooleanValue stopNoBlocks;
   public final BooleanValue reduceVelocity;
   public final BooleanValue ignoreSpeedMotion;
   private final BooleanValue sneakAtRotation;
   private final BooleanValue stopAtRotation;
   public final BooleanValue fastBridge;
   public final BooleanValue disableFastbridgeSafetyFeature;
   public final RandomizedRangeSettings resetFastBridgeAfterXJumps;
   public final RandomizedRangeSettings jumpAfterXBlocks;
   public final RandomizedRangeSettings jumpDelayAfterPlace;
   public final RandomizedRangeSettings startDelay;
   public final BooleanValue moonWalk;
   public final BooleanValue onlyOnGround;
   public final RandomizedRangeSettings moonWalkWideness;
   public final RangeSetting moonWalkStartDistToBlock;
   public final RandomizedRangeSettings moonWalkMiddle;
   public final RandomizedRangeSettings delayToRecalculateMiddle;
   public final RandomizedRangeSettings postPlacementStrafeTicks;
   public final RandomizedRangeSettings minMoonwalkTicks;
   public final RandomizedRangeSettings directionChangeDelay;
   public final BooleanValue sameYBlock;
   public final BooleanValue stopMovementAfterJump;
   public final BooleanValue sameY;
   public final BooleanValue autoJump;
   public final BooleanValue intaveFast2;
   public final BooleanValue tellyBridge;
   public final BooleanValue safeWalk;
   public final BooleanValue safeWalkAir;
   public final BooleanValue safeWalkOnlyDiagonal;
   public final BooleanValue jump;
   public final BooleanValue jumpOnlyWhileSpacePressed;
   public final RandomizedRangeSettings jumpAfterXBlocksForward;
   public final RandomizedRangeSettings jumpAfterXBlocksDiagonal;
   public final DoubleValue timer;
   public final BooleanValue timerDrop;
   public final RangeSetting timerSpeed;
   public final RandomizedRangeSettings motionMultiplierAirForward;
   public final RandomizedRangeSettings motionMultiplierAirStrafe;
   public final RandomizedRangeSettings motionMultiplierGroundForward;
   public final RandomizedRangeSettings motionMultiplierGroundStrafe;
   public final StringValue towerMode;
   public final BooleanValue towerWhileMoving;
   public final DoubleValue constantMotion;
   public final DoubleValue jumpMotion;
   public final StringValue silentMode;
   public final BooleanValue useBiggestStackSilent;
   public final RandomizedRangeSettings silentStartDelay;
   public final RandomizedRangeSettings silentSwitchDelay;
   public final RandomizedRangeSettings stackCountToStartSwitchProcess;
   public final RandomizedRangeSettings backSwitchTickDelay;
   public final BooleanValue dynamicBackSwitchTickDelay;
   private final BooleanValue thirdPersonMode;
   public final BooleanValue hideSneakAnimation;
   public final BooleanValue blockCount;
   private final DoubleValue x;
   private final DoubleValue y;
   private final DoubleValue scale;
   private final BooleanValue backGround;
   private final ColorSetting backgroundColor;
   private final DoubleValue roundFactor;
   public final BooleanValue esp;
   public final ColorSetting espColor;

   // ------------------------------------------------------------------
   // Runtime state (ported from the reference fields)
   // ------------------------------------------------------------------
   private BlockPos lastPlacedBlockPos;
   private BlockPos targetBlockPos;
   private int tellyPredictedBlockDistance;
   private BlockPlacementData blockPlacementData;
   private BlockHitResult overrideRayTrace;
   private final BezierRotationStepper bezierRotationStepper = new BezierRotationStepper();
   private BezierCurve2D bezierCurve;
   private RotationKinematicState rotationKinematicState;
   private Rotation lastBezierRotation;
   private int bezierTickCounter;
   private final TimeHelper lastRightClickTimer = new TimeHelper();
   private final TimeHelper lastPlaceTimer = new TimeHelper();
   private final TimeHelper enableTimer = new TimeHelper();
   private int sneakHoldTicks;
   private int blocksSinceLastSneak;
   private int placedBlocksSinceSneak;
   private double sneakEdgeExpandDist;
   private double ncpTowerStartY;
   private int offGroundTicks;
   private boolean wasSneakingLastTick;
   private boolean isOverSupportBlock;
   private int sneakIntervalBlocksForward;
   private int sneakIntervalBlocksDiagonal;
   private final Intave14TimeBlockPlaceCheck intave14TimeBlockPlaceCheck = new Intave14TimeBlockPlaceCheck();
   private float strafeYawOffset;
   private int hotbarBlockCount;
   private final BridgeClickController bridgeClickController;
   private int moonWalkStrafeDir;
   private int keyBindStrafeCorrectionDir;
   private double moonWalkEdgeExpandDist;
   private float lastTargetYaw;
   private int ticksSinceLastPlace;
   private int moonWalkTicks;
   private int moonWalkDirChangeTicks;
   private int lastAppliedStrafeInput;
   private boolean wasOverMoonWalkBlock;
   private int minOffGroundSneakForward;
   private int maxOffGroundSneakForward;
   private int minOffGroundSneakDiagonal;
   private int maxOffGroundSneakDiagonal;
   private double expandAirYOffset;
   private double lastGroundYField;
   private boolean fastBridgeResetting;
   private int fastBridgePlacedBlocks;
   private int fastBridgeSetupTicks;
   private int fastBridgeJumpCount;
   private int ticksSinceFastBridgePlace;
   private int fastBridgeSneakSetupTicks;
   private double lastFastBridgePosX;
   private double lastFastBridgePosZ;
   private boolean wasCardinalDirection;
   private boolean safeWalkEdgeDetected;
   private boolean fastBridgeJumpHeld;
   private int blocksPlacedSinceJump;
   private boolean yawRandomizationTriggered;
   private boolean pitchRandomizationTriggered;
   private final TickCounter yawRandomizeCounter = new TickCounter();
   private final TickCounter pitchRandomizeCounter = new TickCounter();
   private boolean rightClickHeldOnGround;
   private Vec3 velocityAnchorPos;
   private int watchdogTowerTick;
   private boolean hoverJumpStarted;
   private boolean hoverOffsetActive;
   private final TickCounter strafeCorrectionCounter = new TickCounter();
   private final TickCounter strafeMiddleRecalcCounter = new TickCounter();
   private BlockPos previousTargetBlockPos;
   private int strictYawErrorSign;
   private int lastStrictYawSector;
   private boolean strafeCorrectionActive;
   private final TickCounter silentSwitchCounter = new TickCounter();
   private boolean firstSilentSwitchPending;
   private int selectedBlockSlot;
   private final HashMap<Integer, Integer> slotMinStackThresholds = new HashMap<>();
   private int stopAtStartDelayMs;
   private int lastMoonWalkSide;
   private double strafeCorrectionMiddle;
   private final TickCounter moonWalkMiddleRecalcCounter = new TickCounter();
   private final TickCounter directionChangeDelayCounter = new TickCounter();
   private boolean directionChangePending;
   private boolean reducingVelocity;
   private boolean waitingForStartEdge;
   private boolean hasPlacedFirstBlock;
   private int ticksSinceFirstPlace;
   private int startEdgeSneakTicks;
   private final TickCounter startAtEdgeDelayCounter = new TickCounter();
   private boolean initialStrafeDirectionPending;
   private int savedThirdPersonView = -1;
   private int ticksSinceDirectionChange;
   private int postDirectionChangeSneakTicks;
   private boolean keepInitialPitch;
   private float cachedStrictRotationYaw;
   private float cachedStrictMoveYaw;
   private boolean sneakingOnGroundForEdge;
   private boolean placedBlockSinceEnable;
   private float minimalMouseYawOffset;
   private float minimalMousePitchOffset;
   private final TimeHelper minimalMouseMoveTimer = new TimeHelper();
   private final TickCounter minimalMouseMoveCounter = new TickCounter();
   private int minimalMouseMoveIntervalMs;
   private int minimalMouseMoveDurationTicks;
   private boolean sameYBlockJumpActive;
   private double sameYBlockBaseY;
   private boolean sameYBlockResetPending;
   private boolean sameYBlockTopPlaced;
   private boolean stopMovementUntilLand;
   private double intaveBlockPlacePenalty;

   public Scaffold() {
      super("Scaffold", "Gerüst", new Color(182, 194, 207), Categorys.WORLD);

      // ---- groups -------------------------------------------------
      this.rotations = new SettingGroup(this, "Rotations", true);
      this.rotationSpeed = new SettingGroup(this, "RotationSpeed", true, this.rotations);
      SettingGroup blockClutchRotationSpeed = new SettingGroup(this, "BlockClutchRotationSpeed", true, this.rotationSpeed);
      this.blockClutchRotationSpeed = blockClutchRotationSpeed;
      this.rotationRandomization = new SettingGroup(this, "RotationRandomization", true, this.rotations);
      this.staticPitchSettings = new SettingGroup(this, "StaticPitchSettings", true, this.rotations);
      this.strafeSettings = new SettingGroup(this, "StrafeSettings", true, this.rotations);
      this.clicking = new SettingGroup(this, "Clicking", true);
      this.movement = new SettingGroup(this, "Movement", true);
      this.sneaking = new SettingGroup(this, "Sneaking", true, this.movement);
      this.fastBridging = new SettingGroup(this, "FastBridging", true, this.movement);
      this.moonWalking = new SettingGroup(this, "MoonWalking", true, this.movement);
      this.sameYBlockGroup = new SettingGroup(this, "SameYBlockGroup", true, this.movement);
      this.sameYGroup = new SettingGroup(this, "SameYGroup", true, this.movement);
      this.safeWalkGroup = new SettingGroup(this, "SafeWalkGroup", true, this.movement);
      this.jumpGroup = new SettingGroup(this, "JumpGroup", true, this.movement);
      this.timeGroup = new SettingGroup(this, "TimeGroup", true, this.movement);
      this.motionMultiplier = new SettingGroup(this, "MotionMultiplier", true, this.movement);
      this.miscellaneous = new SettingGroup(this, "Miscellaneous", true);
      this.visuals = new SettingGroup(this, "Visuals", true);

      // ---- RotationSpeed -------------------------------------------
      this.modeNew = new BooleanValue(this, "ModeNew", false, this.rotationSpeed);
      this.aimSpeed = new DoubleValue(this, "AimSpeed", 50.0, 0.0, 100.0, 0, this.rotationSpeed);
      this.yawSpeed = new RandomizedRangeSettings(this, "YawSpeed", 30.0, 50.0, 0.0, 180.0, 1, this.rotationSpeed).withoutNotInARow();
      this.pitchSpeed = new RandomizedRangeSettings(this, "PitchSpeed", 30.0, 50.0, 0.0, 180.0, 1, this.rotationSpeed).withoutNotInARow();
      this.yawAcceleration = new RandomizedRangeSettings(this, "YawAcceleration", 7.0, 15.0, 1.0, 180.0, 1, this.rotationSpeed).withoutNotInARow();
      this.pitchAcceleration = new RandomizedRangeSettings(this, "PitchAcceleration", 7.0, 15.0, 1.0, 180.0, 1, this.rotationSpeed).withoutNotInARow();
      this.customBlockClutchRotationSpeeds = new BooleanValue(this, "CustomBlockClutchRotationSpeeds", false, this.rotationSpeed);
      this.blockClutchModeNew = new BooleanValue(this, "BlockClutchModeNew", false, blockClutchRotationSpeed);
      this.blockClutchAimSpeed = new DoubleValue(this, "BlockClutchAimSpeed", 50.0, 0.0, 100.0, 0, blockClutchRotationSpeed);
      this.blockClutchYawSpeed = new RandomizedRangeSettings(this, "BlockClutchYawSpeed", 30.0, 50.0, 0.0, 180.0, 1, blockClutchRotationSpeed).withoutNotInARow();
      this.blockClutchPitchSpeed = new RandomizedRangeSettings(this, "BlockClutchPitchSpeed", 30.0, 50.0, 0.0, 180.0, 1, blockClutchRotationSpeed).withoutNotInARow();
      this.blockClutchYawAcceleration = new RandomizedRangeSettings(this, "BlockClutchYawAcceleration", 7.0, 15.0, 1.0, 180.0, 1, blockClutchRotationSpeed).withoutNotInARow();
      this.blockClutchPitchAcceleration = new RandomizedRangeSettings(this, "BlockClutchPitchAcceleration", 7.0, 15.0, 1.0, 180.0, 1, blockClutchRotationSpeed).withoutNotInARow();
      this.keepRotationsAfterModuleDisable = new RandomizedRangeSettings(this, "KeepRotationsAfterModuleDisable", 3.0, 5.0, 0.0, 20.0, 0, this.rotationSpeed);

      // ---- RotationRandomization -----------------------------------
      this.randomizePitch = new BooleanValue(this, "RandomizePitch", false, this.rotationRandomization);
      this.randomizePitchChanceWhileYawRotation = new DoubleValue(this, "RandomizePitchChanceWhileYawRotation", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.randomizePitchChanceOnBlock = new DoubleValue(this, "RandomizePitchChanceOnBlock", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.randomizePitchChanceInAir = new DoubleValue(this, "RandomizePitchChanceInAir", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.otherPitchRandomization = new BooleanValue(this, "OtherPitchRandomization", false, this.rotationRandomization);
      this.randomizePitchVal = new RandomizedRangeSettings(this, "RandomizePitchVal", -1.0, 1.0, -10.0, 10.0, 2, this.rotationRandomization);
      this.randomizePitchInterval = new RandomizedRangeSettings(this, "RandomizePitchInterval", 2.0, 4.0, 0.0, 20.0, 0, this.rotationRandomization);
      this.randomizeYaw = new BooleanValue(this, "RandomizeYaw", false, this.rotationRandomization);
      this.randomizeYawChanceWhilePitchRotation = new DoubleValue(this, "RandomizeYawChanceWhilePitchRotation", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.randomizeYawChanceOnBlock = new DoubleValue(this, "RandomizeYawChanceOnBlock", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.randomizeYawChanceOnAir = new DoubleValue(this, "RandomizeYawChanceOnAir", 100.0, 0.0, 100.0, 0, this.rotationRandomization);
      this.otherYawRandomization = new BooleanValue(this, "OtherYawRandomization", false, this.rotationRandomization);
      this.randomizeYawVal = new RandomizedRangeSettings(this, "RandomizeYawVal", -1.0, 1.0, -10.0, 10.0, 2, this.rotationRandomization);
      this.randomizeYawInterval = new RandomizedRangeSettings(this, "RandomizeYawInterval", 2.0, 4.0, 0.0, 20.0, 0, this.rotationRandomization);

      // ---- StaticPitch ---------------------------------------------
      this.staticPitchBool = new BooleanValue(this, "StaticPitchBool", false, this.staticPitchSettings);
      this.staticPitchAtJump = new BooleanValue(this, "StaticPitchAtJump", false, this.staticPitchSettings);
      this.staticPitchRandomizeOnlyAtStart = new BooleanValue(this, "StaticPitchRandomizeOnlyAtStart", false, this.staticPitchSettings);
      this.ignoreStaticPitchForBlockClutches = new BooleanValue(this, "IgnoreStaticPitchForBlockClutches", false, this.staticPitchSettings);
      this.staticPitch = new RandomizedRangeSettings(this, "StaticPitch", 80.0, 80.0, 0.0, 90.0, 2, this.staticPitchSettings);
      this.staticPitchBoolDiagonal = new BooleanValue(this, "StaticPitchBoolDiagonal", false, this.staticPitchSettings);
      this.staticPitchAtJumpDiagonal = new BooleanValue(this, "StaticPitchAtJumpDiagonal", false, this.staticPitchSettings);
      this.staticPitchRandomizeOnlyAtStartDiagonal = new BooleanValue(this, "StaticPitchRandomizeOnlyAtStartDiagonal", false, this.staticPitchSettings);
      this.ignoreStaticPitchForBlockClutchesDiagonal = new BooleanValue(this, "IgnoreStaticPitchForBlockClutchesDiagonal", false, this.staticPitchSettings);
      this.staticPitchDiagonal = new RandomizedRangeSettings(this, "StaticPitchDiagonal", 80.0, 80.0, 0.0, 90.0, 2, this.staticPitchSettings);
      this.minimalMouseMovement = new BooleanValue(this, "MinimalMouseMovement", false, this.staticPitchSettings);

      // ---- Rotations misc ------------------------------------------
      this.reduceYawRotation = new BooleanValue(this, "ReduceYawRotation", false, this.rotations);
      this.strictYaw = new BooleanValue(this, "StrictYaw", false, this.rotations);
      this.strictYawIncorrectFactor = new RandomizedRangeSettings(this, "StrictYawIncorrectFactor", 1.5, 3.0, 0.0, 6.0, 2, this.rotations);
      this.startDelayAfterDirectionChange = new RandomizedRangeSettings(this, "StartDelayAfterDirectionChange", 0.0, 0.0, 0.0, 20.0, 0, this.rotations);
      this.ignoreStartDelayAfterDirectionChangeAtBlockClutch = new BooleanValue(this, "IgnoreStartDelayAfterDirectionChangeAtBlockClutch", false, this.rotations);
      this.changeDirectionOnlyIfBlockUnderYou = new BooleanValue(this, "ChangeDirectionOnlyIfBlockUnderYou", false, this.rotations);
      this.rotateWithMovement = new BooleanValue(this, "RotateWithMovement", true, this.rotations);
      this.rotateWithMovementOnlyOrthogonal = new BooleanValue(this, "RotateWithMovementOnlyOrthogonal", false, this.rotations);
      this.improve = new BooleanValue(this, "Improve", true, this.rotations);
      this.improveOnlyAtClutch = new BooleanValue(this, "ImproveOnlyAtClutch", false, this.rotations);
      this.extraBlockSearch = new BooleanValue(this, "ExtraBlockSearch", true, this.rotations);
      this.extraBlockSearchOnlyAtClutch = new BooleanValue(this, "ExtraBlockSearchOnlyAtClutch", false, this.rotations);

      // ---- StrafeSettings ------------------------------------------
      this.strafe = new BooleanValue(this, "Strafe", false, this.strafeSettings);
      this.strafeOnlyWhileJump = new BooleanValue(this, "StrafeOnlyWhileJump", false, this.strafeSettings);
      this.strafeDegree = new RandomizedRangeSettings(this, "StrafeDegree", 40.0, 45.0, 1.0, 50.0, 2, this.strafeSettings);
      this.strafeWidth = new RandomizedRangeSettings(this, "StrafeWidth", 0.35, 0.39, 0.0, 0.4, 2, this.strafeSettings);
      this.correctRotationWhileBuilding = new BooleanValue(this, "CorrectRotationWhileBuilding", true, this.strafeSettings);
      this.correctStrafeWithKeyBinds = new BooleanValue(this, "CorrectStrafeWithKeyBinds", true, this.strafeSettings);
      this.correctStrafeWithKeyBindsCage = new BooleanValue(this, "CorrectStrafeWithKeyBindsCage", false, this.strafeSettings);
      this.correctStrafeWithKeyBindsWidth = new RandomizedRangeSettings(this, "CorrectStrafeWithKeyBindsWidth", -0.05, 0.05, -0.3, 0.3, 2, this.strafeSettings);
      this.correctStrafeWithKeyBindsDuration = new RandomizedRangeSettings(this, "CorrectStrafeWithKeyBindsDuration", 1.0, 3.0, 1.0, 5.0, 0, this.strafeSettings);
      this.correctStrafeWithKeyBindsMiddle = new RandomizedRangeSettings(this, "CorrectStrafeWithKeyBindsMiddle", 0.5, 0.5, 0.2, 0.8, 2, this.strafeSettings);
      this.correctStrafeWithKeyBindsMiddleExclusion = new RangeSetting(this, "CorrectStrafeWithKeyBindsMiddleExclusion", 0.0, 0.0, 0.2, 0.8, 2, this.strafeSettings);
      this.correctStrafeWithKeyBindsDelayToRecalculateMiddle = new RandomizedRangeSettings(this, "CorrectStrafeWithKeyBindsDelayToRecalculateMiddle", 15.0, 30.0, 0.0, 40.0, 0, this.strafeSettings);

      // ---- rotations edge/flick/intave -----------------------------
      this.startAtEdge = new BooleanValue(this, "StartAtEdge", false, this.rotations);
      this.startAtEdgeDelay = new RandomizedRangeSettings(this, "StartAtEdgeDelay", 2.0, 4.0, 0.0, 10.0, 0, this.rotations);
      this.ignoreStartAtEdgeAtBlockClutch = new BooleanValue(this, "IgnoreStartAtEdgeAtBlockClutch", false, this.rotations);
      this.edgeRotateCheck = new BooleanValue(this, "EdgeRotateCheck", false, this.rotations);
      this.edgePlaceCheck = new BooleanValue(this, "EdgePlaceCheck", false, this.rotations);
      this.flickMode = new StringValue(this, "FlickMode", "None", new String[]{"None", "Simple", "Jump"}, this.rotations);
      this.flickUserStrafeSettingForForwardLooking = new BooleanValue(this, "FlickUserStrafeSettingForForwardLooking", false, this.rotations);
      this.otherRotation = new BooleanValue(this, "OtherRotation", true, this.rotations);
      this.recycleRotation = new BooleanValue(this, "RecycleRotation", false, this.rotations);
      this.intave = new BooleanValue(this, "Intave", true, this.rotations);
      this.intaveSafe = new BooleanValue(this, "IntaveSafe", true, this.rotations);
      this.intaveFast = new BooleanValue(this, "IntaveFast", false, this.rotations);
      this.pitchSelection = new StringValue(this, "PitchSelection", "Nearest", new String[]{"Nearest", "Furthest", "Highest", "Lowest", "Mid", "Random"}, this.rotations);
      this.maxPitchCorrection = new DoubleValue(this, "MaxPitchCorrection", 180.0, 0.0, 180.0, 2, this.rotations);
      this.maxPitchCorrectionAtBlockClutch = new DoubleValue(this, "MaxPitchCorrectionAtBlockClutch", 180.0, 0.0, 180.0, 2, this.rotations);
      this.expand = new BooleanValue(this, "Expand", false, this.rotations);
      this.expandLength = new DoubleValue(this, "ExpandLength", 1.0, 1.0, 10.0, 1, this.rotations);

      // ---- Clicking ------------------------------------------------
      this.noSwing = new BooleanValue(this, "NoSwing", false, this.clicking);
      this.serverSideNoSwing = new BooleanValue(this, "ServerSideNoSwing", false, this.clicking);
      this.cps = new RandomizedRangeSettings(this, "CPS", 10.0, 20.0, 0.0, 40.0, 0, this.clicking);
      this.dcpsMode = new StringValue(this, "DCPSMode", "External", new String[]{"Internal", "External"}, this.clicking);
      this.dcps = new RandomizedRangeSettings(this, "DCPS", 2.0, 4.0, 0.0, 20.0, 0, this.clicking);
      this.forcePlaceIfYouWouldFallDown = new BooleanValue(this, "ForcePlaceIfYouWouldFallDown", true, this.clicking);
      this.alwaysPlaceWhenPossible = new BooleanValue(this, "AlwaysPlaceWhenPossible", true, this.clicking);
      this.clickPause = new BooleanValue(this, "ClickPause", false, this.clicking);
      this.delayClick = new BooleanValue(this, "DelayClick", false, this.clicking);
      this.oneClick = new BooleanValue(this, "OneClick", false, this.clicking);
      this.stopClickingAtSneaking = new BooleanValue(this, "StopClickingAtSneaking", false, this.clicking);
      this.maxYawRotationDeltaToPlaceBlocks = new DoubleValue(this, "MaxYawRotationDeltaToPlaceBlocks", 180.0, 0.0, 180.0, 2, this.clicking);
      this.maxPitchRotationDeltaToPlaceBlocks = new DoubleValue(this, "MaxPitchRotationDeltaToPlaceBlocks", 180.0, 0.0, 180.0, 2, this.clicking);
      this.maxYawRotationDeltaToPlaceBlocksAtBlockClutch = new DoubleValue(this, "MaxYawRotationDeltaToPlaceBlocksAtBlockClutch", 180.0, 0.0, 180.0, 2, this.clicking);
      this.maxPitchRotationDeltaToPlaceBlocksAtBlockClutch = new DoubleValue(this, "MaxPitchRotationDeltaToPlaceBlocksAtBlockClutch", 180.0, 0.0, 180.0, 2, this.clicking);

      // ---- Movement / Sneaking -------------------------------------
      this.removeSneakStop = new BooleanValue(this, "RemoveSneakStop", false, this.movement);
      this.sneak = new BooleanValue(this, "Sneak", false, this.sneaking);
      this.timeJumpForOneStackForward = new BooleanValue(this, "TimeJumpForOneStackForward", false, this.sneaking);
      this.oneStackForward = new BooleanValue(this, "OneStackForward", false, this.sneaking);
      this.minOffGroundSneakTickForward = new RangeSetting(this, "MinOffGroundSneakTickForward", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.maxOffGroundSneakTickForward = new RangeSetting(this, "MaxOffGroundSneakTickForward", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.oneStackDiagonal = new BooleanValue(this, "OneStackDiagonal", false, this.sneaking);
      this.minOffGroundSneakTickDiagonal = new RangeSetting(this, "MinOffGroundSneakTickDiagonal", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.maxOffGroundSneakTickDiagonal = new RangeSetting(this, "MaxOffGroundSneakTickDiagonal", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.sneakTicks = new RandomizedRangeSettings(this, "SneakTicks", 2.0, 4.0, 0.0, 10.0, 0, this.sneaking);
      this.startSneakDistToBlock = new RangeSetting(this, "StartSneakDistToBlock", 0.05, 0.2, -0.2, 0.5, 2, this.sneaking);
      this.sneakBlocksForward = new RangeSetting(this, "SneakBlocksForward", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.sneakBlocksDiagonal = new RangeSetting(this, "SneakBlocksDiagonal", 0.0, 0.0, 0.0, 10.0, 0, this.sneaking);
      this.sneakSlowDown = new DoubleValue(this, "SneakSlowDown", 0.3, 0.0, 1.0, 2, this.sneaking);
      this.earlySneakCalculation = new BooleanValue(this, "EarlySneakCalculation", false, this.sneaking);
      this.earlySneakCalculationOnlyAtSpeedEffect = new BooleanValue(this, "EarlySneakCalculationOnlyAtSpeedEffect", false, this.sneaking);
      this.adhsMode = new StringValue(this, "ADHSMode", "None", new String[]{"None", "ADS", "ADHS"}, this.sneaking);
      this.moveFix = new StringValue(this, "MoveFix", "None", new String[]{"None", "Default", "Advanced"}, this.sneaking);
      this.moveFixIntave = new BooleanValue(this, "MoveFixIntave", false, this.sneaking);
      this.mode = new StringValue(this, "Mode", "None", new String[]{"None", "AllDirection", "AllDirectionMotion"}, this.sneaking);
      this.jumpSprint = new BooleanValue(this, "JumpSprint", false, this.sneaking);
      this.hover = new BooleanValue(this, "Hover", false, this.sneaking);
      this.stopAtStart = new BooleanValue(this, "StopAtStart", false, this.sneaking);
      this.safeWalkNoBlocks = new BooleanValue(this, "SafeWalkNoBlocks", false, this.sneaking);
      this.sneakNoBlocks = new BooleanValue(this, "SneakNoBlocks", false, this.sneaking);
      this.stopNoBlocks = new BooleanValue(this, "StopNoBlocks", false, this.sneaking);
      this.reduceVelocity = new BooleanValue(this, "ReduceVelocity", false, this.sneaking);
      this.ignoreSpeedMotion = new BooleanValue(this, "IgnoreSpeedMotion", false, this.sneaking);
      this.sneakAtRotation = new BooleanValue(this, "SneakAtRotation", false, this.sneaking);
      this.stopAtRotation = new BooleanValue(this, "StopAtRotation", false, this.sneaking);

      // ---- FastBridging --------------------------------------------
      this.fastBridge = new BooleanValue(this, "FastBridge", false, this.fastBridging);
      this.disableFastbridgeSafetyFeature = new BooleanValue(this, "DisableFastbridgeSafetyFeature", false, this.fastBridging);
      this.resetFastBridgeAfterXJumps = new RandomizedRangeSettings(this, "ResetFastBridgeAfterXJumps", 7.0, 8.0, 0.0, 12.0, 0, this.fastBridging);
      this.jumpAfterXBlocks = new RandomizedRangeSettings(this, "JumpAfterXBlocks", 8.0, 8.0, 0.0, 9.0, 0, this.fastBridging);
      this.jumpDelayAfterPlace = new RandomizedRangeSettings(this, "JumpDelayAfterPlace", 0.0, 0.0, 0.0, 1.0, 0, this.fastBridging);
      this.startDelay = new RandomizedRangeSettings(this, "StartDelay", 10.0, 13.0, 8.0, 20.0, 0, this.fastBridging);

      // ---- MoonWalking ---------------------------------------------
      this.moonWalk = new BooleanValue(this, "MoonWalk", true, this.moonWalking);
      this.onlyOnGround = new BooleanValue(this, "OnlyOnGround", false, this.moonWalking);
      this.moonWalkWideness = new RandomizedRangeSettings(this, "MoonWalkWideness", 0.05, 0.1, 0.0, 0.3, 2, this.moonWalking);
      this.moonWalkStartDistToBlock = new RangeSetting(this, "MoonWalkStartDistToBlock", 0.05, 0.2, -0.2, 0.5, 2, this.moonWalking);
      this.moonWalkMiddle = new RandomizedRangeSettings(this, "MoonWalkMiddle", 0.5, 0.5, 0.2, 0.8, 2, this.moonWalking);
      this.delayToRecalculateMiddle = new RandomizedRangeSettings(this, "DelayToRecalculateMiddle", 15.0, 30.0, 0.0, 40.0, 0, this.moonWalking);
      this.postPlacementStrafeTicks = new RandomizedRangeSettings(this, "PostPlacementStrafeTicks", 0.0, 0.0, 0.0, 8.0, 0, this.moonWalking);
      this.minMoonwalkTicks = new RandomizedRangeSettings(this, "MinMoonwalkTicks", 0.0, 0.0, 0.0, 10.0, 0, this.moonWalking);
      this.directionChangeDelay = new RandomizedRangeSettings(this, "DirectionChangeDelay", 0.0, 0.0, 0.0, 3.0, 0, this.moonWalking);

      // ---- SameYBlock / SameY / SafeWalk / Jump ---------------------
      this.sameYBlock = new BooleanValue(this, "SameYBlock", false, this.sameYBlockGroup);
      this.stopMovementAfterJump = new BooleanValue(this, "StopMovementAfterJump", true, this.sameYBlockGroup);
      this.sameY = new BooleanValue(this, "SameY", false, this.sameYGroup);
      this.autoJump = new BooleanValue(this, "AutoJump", false, this.sameYGroup);
      this.intaveFast2 = new BooleanValue(this, "IntaveFast2", true, this.sameYGroup);
      this.tellyBridge = new BooleanValue(this, "TellyBridge", false, this.sameYGroup);
      this.safeWalk = new BooleanValue(this, "SafeWalk", false, this.safeWalkGroup);
      this.safeWalkAir = new BooleanValue(this, "SafeWalkAir", false, this.safeWalkGroup);
      this.safeWalkOnlyDiagonal = new BooleanValue(this, "SafeWalkOnlyDiagonal", false, this.safeWalkGroup);
      this.jump = new BooleanValue(this, "Jump", false, this.jumpGroup);
      this.jumpOnlyWhileSpacePressed = new BooleanValue(this, "JumpOnlyWhileSpacePressed", false, this.jumpGroup);
      this.jumpAfterXBlocksForward = new RandomizedRangeSettings(this, "JumpAfterXBlocksForward", 6.0, 6.0, 0.0, 10.0, 0, this.jumpGroup);
      this.jumpAfterXBlocksDiagonal = new RandomizedRangeSettings(this, "JumpAfterXBlocksDiagonal", 6.0, 6.0, 0.0, 10.0, 0, this.jumpGroup);

      // ---- TimeGroup / MotionMultiplier -----------------------------
      this.timer = new DoubleValue(this, "Timer", 1.0, 0.1, 4.0, 2, this.timeGroup);
      this.timerDrop = new BooleanValue(this, "TimerDrop", false, this.timeGroup);
      this.timerSpeed = new RangeSetting(this, "TimerSpeed", 0.1, 50.0, 0.0, 50.0, 2, this.timeGroup);
      this.motionMultiplierAirForward = new RandomizedRangeSettings(this, "MotionMultiplierAirForward", 1.0, 1.0, 0.1, 2.0, 2, this.motionMultiplier);
      this.motionMultiplierAirStrafe = new RandomizedRangeSettings(this, "MotionMultiplierAirStrafe", 1.0, 1.0, 0.1, 2.0, 2, this.motionMultiplier);
      this.motionMultiplierGroundForward = new RandomizedRangeSettings(this, "MotionMultiplierGroundForward", 1.0, 1.0, 0.1, 2.0, 2, this.motionMultiplier);
      this.motionMultiplierGroundStrafe = new RandomizedRangeSettings(this, "MotionMultiplierGroundStrafe", 1.0, 1.0, 0.1, 2.0, 2, this.motionMultiplier);

      // ---- Miscellaneous --------------------------------------------
      this.towerMode = new StringValue(this, "TowerMode", "Legit", new String[]{"Legit", "Intave1", "Intave2", "NCP", "NCPFast", "Verus", "ConstantMotion", "Jump"}, this.miscellaneous);
      this.towerWhileMoving = new BooleanValue(this, "TowerWhileMoving", false, this.miscellaneous);
      this.constantMotion = new DoubleValue(this, "ConstantMotion", 0.3, 0.01, 0.4, 2, this.miscellaneous);
      this.jumpMotion = new DoubleValue(this, "JumpMotion", 0.5, 0.37, 1.0, 2, this.miscellaneous);
      this.silentMode = new StringValue(this, "SilentMode", "Default", new String[]{"None", "Legit", "Default", "Exploit"}, this.miscellaneous);
      this.useBiggestStackSilent = new BooleanValue(this, "UseBiggestStackSilent", false, this.miscellaneous);
      this.silentStartDelay = new RandomizedRangeSettings(this, "SilentStartDelay", 0.0, 0.0, 0.0, 10.0, 0, this.miscellaneous);
      this.silentSwitchDelay = new RandomizedRangeSettings(this, "SilentSwitchDelay", 0.0, 0.0, 0.0, 10.0, 0, this.miscellaneous);
      this.stackCountToStartSwitchProcess = new RandomizedRangeSettings(this, "StackCountToStartSwitchProcess", 0.0, 0.0, 0.0, 5.0, 0, this.miscellaneous);
      this.backSwitchTickDelay = new RandomizedRangeSettings(this, "BackSwitchTickDelay", 5.0, 10.0, 0.0, 40.0, 0, this.miscellaneous);
      this.dynamicBackSwitchTickDelay = new BooleanValue(this, "DynamicBackSwitchTickDelay", true, this.miscellaneous);

      // ---- Visuals ---------------------------------------------------
      this.thirdPersonMode = new BooleanValue(this, "ThirdPersonMode", false, this.visuals);
      this.hideSneakAnimation = new BooleanValue(this, "HideSneakAnimation", false, this.visuals);
      this.blockCount = new BooleanValue(this, "BlockCount", true, this.visuals);
      this.x = new DoubleValue(this, "X", 50.0, 0.0, 100.0, 2, this.visuals);
      this.y = new DoubleValue(this, "Y", 53.0, 0.0, 100.0, 2, this.visuals);
      this.scale = new DoubleValue(this, "Scale", 2.0, 1.0, 4.0, 1, this.visuals);
      this.backGround = new BooleanValue(this, "BackGround", true, this.visuals);
      this.backgroundColor = new ColorSetting(this, "BackgroundColor", new Color(30, 30, 30, 160), this.visuals);
      this.roundFactor = new DoubleValue(this, "RoundFactor", 5.0, 0.0, 11.0, 0, this.visuals);
      this.esp = new BooleanValue(this, "ESP", true, this.visuals);
      this.espColor = new ColorSetting(this, "ESPColor", new Color(255, 255, 255, 60), this.visuals);

      this.bridgeClickController = new BridgeClickController(this.cps, this.dcpsMode, this.dcps,
         this.alwaysPlaceWhenPossible, this.oneClick, this.delayClick);
      this.stopAtStartDelayMs = DefaultRandomGenerator.instance.nextInt(100, 200);
      this.minimalMouseMoveIntervalMs = DefaultRandomGenerator.instance.nextInt(750, 1500);
      this.minimalMouseMoveDurationTicks = DefaultRandomGenerator.instance.nextInt(1, 2);
   }

   // ------------------------------------------------------------------
   // Lifecycle
   // ------------------------------------------------------------------

   @Override
   public void onEnable() {
      if (this.mc.player == null) {
         return;
      }
      this.enableTimer.reset();
      this.lastPlacedBlockPos = null;
      this.targetBlockPos = null;
      this.previousTargetBlockPos = null;
      this.blockPlacementData = null;
      this.hasPlacedFirstBlock = false;
      this.ticksSinceFirstPlace = 0;
      this.placedBlockSinceEnable = false;
      this.ticksSinceLastPlace = 0;
      this.placedBlocksSinceSneak = 0;
      this.blocksSinceLastSneak = 0;
      this.blocksPlacedSinceJump = 0;
      this.sneakHoldTicks = 0;
      this.offGroundTicks = 0;
      this.sneakEdgeExpandDist = 0.0;
      this.waitingForStartEdge = this.startAtEdge.getValue();
      this.startEdgeSneakTicks = 0;
      this.lastTargetYaw = 0.0F;
      this.initialStrafeDirectionPending = true;
      this.directionChangePending = false;
      this.savedThirdPersonView = this.mc.options.getCameraType().ordinal();
      this.keepInitialPitch = false;
      this.lastStrictYawSector = -1;
      this.sameYBlockTopPlaced = false;
      this.sameYBlockResetPending = false;
      this.sameYBlockJumpActive = false;
      this.sameYBlockBaseY = this.mc.player.getY();
      this.stopMovementUntilLand = false;
      this.intave14TimeBlockPlaceCheck.reset();
      this.bridgeClickController.reset();
      this.keepRotationsAfterModuleDisable.nextValue();
   }

   @Override
   public void onDisable() {
      PlayerInputBridge.reset();
      SafeWalkBridge.reset();
      ClickControl.reset();
      ClientManagers.rotationController.release(this);
      this.selectedBlockSlot = -1;
      this.slotMinStackThresholds.clear();
      this.rotationKinematicState = null;
      this.bezierCurve = null;
      this.bezierTickCounter = 0;
      if (this.savedThirdPersonView >= 0 && this.mc.options != null) {
         net.minecraft.client.CameraType[] types = net.minecraft.client.CameraType.values();
         if (this.savedThirdPersonView < types.length) {
            this.mc.options.setCameraType(types[this.savedThirdPersonView]);
         }
      }
   }

   private boolean canRunScaffoldInCurrentScreen() {
      return this.mc.screen == null || this.mc.screen instanceof NewGuiScreen;
   }

   /** Reference updateEventSubscriptions listed 16 events; this port drives everything from onTick + onRotationApplied. */
   @Override
   public void onTick() {
      if (this.mc.player == null || this.mc.level == null || !this.isToggled()) {
         return;
      }
      if (this.mc.player.onGround()) {
         this.rightClickHeldOnGround = this.mc.options.keyUse.isDown();
         this.offGroundTicks = 0;
         this.lastGroundYField = this.mc.player.getY();
      } else {
         this.offGroundTicks++;
      }

      // suppress vanilla clicks while the module owns the interaction
      // (reference onClick: event.cancel + blockAllClicks)
      ClickControl.blockVanillaUse = this.canRunScaffoldInCurrentScreen();
      ClickControl.blockVanillaAttack = this.canRunScaffoldInCurrentScreen();

      if (this.waitingForStartEdge && this.mc.player.onGround()
         && !BlockUtil.isFullBlock(BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ()))) {
         if (this.checkBlockClutchState(true)) {
            this.waitingForStartEdge = false;
         }
      } else if (this.waitingForStartEdge && !this.startAtEdge.getValue()) {
         this.waitingForStartEdge = false;
      }

      if (this.canRunScaffoldInCurrentScreen()) {
         // early-tick bookkeeping
         this.updateSneakSupportState();
         this.hotbarBlockCount = this.countHotbarBlocks();
         this.updateSelectedBlockSlot();
         this.applyTowerModes();
         this.updateSameYBookkeeping();

         // block search + rotation request (reference onEarlyTick)
         this.blockPlacementData = this.findBlockPlacementData();
         BlockPos oldTarget = this.targetBlockPos;
         this.targetBlockPos = this.blockPlacementData != null ? this.blockPlacementData.getBlockPos() : null;
         if (this.previousTargetBlockPos == null) {
            this.previousTargetBlockPos = this.targetBlockPos;
         }
         if (this.targetBlockPos != null && oldTarget != null && !this.targetBlockPos.equals(oldTarget)) {
            this.previousTargetBlockPos = oldTarget;
         }

         this.overrideRayTrace = null;
         if (!this.waitingForStartEdge) {
            if (this.expand.getValue()) {
               this.updateExpandRotation();
            } else {
               this.updateStandardRotation();
            }
         }
      }

      // input / sprint / safewalk bridges for the next player tick
      this.updateInputBridge();
      this.updateSprintBridge();
      this.updateSafeWalkBridge();

      this.yawRandomizeCounter.increment();
      this.pitchRandomizeCounter.increment();
      this.strafeCorrectionCounter.increment();
      this.strafeMiddleRecalcCounter.increment();
      this.directionChangeDelayCounter.increment();
      this.startAtEdgeDelayCounter.increment();
      this.ticksSinceDirectionChange++;
      this.ticksSinceLastPlace++;
      this.moonWalkMiddleRecalcCounter.increment();

      // reference onPreMoveEntity: scale the per-tick horizontal motion
      if (!this.waitingForStartEdge && this.mc.player != null) {
         RotationController controller = ClientManagers.rotationController;
         boolean nearCardinal = RotationUtil.isNearCardinalYaw(controller.getPreviousRotation().yaw);
         RandomizedRangeSettings setting;
         if (this.mc.player.onGround()) {
            setting = nearCardinal ? this.motionMultiplierGroundForward : this.motionMultiplierGroundStrafe;
         } else {
            setting = nearCardinal ? this.motionMultiplierAirForward : this.motionMultiplierAirStrafe;
         }
         double factor = setting.nextValue();
         if (factor != 1.0) {
            Vec3 motion = this.mc.player.getDeltaMovement();
            this.mc.player.setDeltaMovement(motion.x * factor, motion.y, motion.z * factor);
         }
      }
   }

   // ------------------------------------------------------------------
   // Input bridge (reference onPreMoveInput)
   // ------------------------------------------------------------------

   private void updateSneakSupportState() {
      if (this.mc.player == null || this.mc.level == null) {
         return;
      }
      if (!this.isEarlySneakCalculationActive()) {
         return;
      }
      this.isOverSupportBlock = false;
      Iterable<net.minecraft.world.phys.shapes.VoxelShape> collisions =
         this.mc.level.getCollisions(this.mc.player, this.mc.player.getBoundingBox().move(0.0, -1.0, 0.0));
      boolean movingX = Math.abs(this.mc.player.getDeltaMovement().x) > 0.02;
      boolean movingZ = Math.abs(this.mc.player.getDeltaMovement().z) > 0.02;
      double halfWidth = this.mc.player.getBbWidth() / 2.0;
      net.minecraft.world.phys.AABB feet = this.mc.player.getBoundingBox()
         .inflate(-halfWidth, 0.0, -halfWidth).move(0.0, -1.0, 0.0);
      for (net.minecraft.world.phys.shapes.VoxelShape shape : collisions) {
         net.minecraft.world.phys.AABB support = shape.bounds()
            .inflate(movingX ? this.sneakEdgeExpandDist : 0.0, 0.0, movingZ ? this.sneakEdgeExpandDist : 0.0);
         if (feet.intersects(support)) {
            this.isOverSupportBlock = true;
            break;
         }
      }
   }

   private void updateSameYBookkeeping() {
      if (this.mc.player == null) {
         return;
      }
      if (this.sameYBlock.getValue()) {
         if (this.mc.options.keyUse.isDown()) {
            this.sameYBlockResetPending = true;
            this.sameYBlockTopPlaced = false;
            this.sameYBlockJumpActive = false;
         }
         if (this.sameYBlockResetPending && this.mc.player.onGround()) {
            this.sameYBlockBaseY = this.mc.player.getY();
            this.sameYBlockResetPending = false;
         }
      } else {
         this.sameYBlockTopPlaced = false;
         this.sameYBlockJumpActive = false;
      }
   }

   private void updateInputBridge() {
      if (this.mc.player == null || this.mc.player.input == null) {
         return;
      }
      boolean jumpKeyDown = this.mc.options.keyJump.isDown();
      boolean sneaking = false;
      boolean jumping = false;
      boolean suppressJump = false;
      boolean stopMovement = false;
      float sneakMultiplier = -1.0F;
      net.minecraft.world.entity.player.Input keys = this.mc.player.input.keyPresses;
      boolean moving = keys.forward() || keys.backward() || keys.left() || keys.right();

      if (this.waitingForStartEdge || !this.canRunScaffoldInCurrentScreen()) {
         PlayerInputBridge.forcedSneak = null;
         PlayerInputBridge.forcedJump = null;
         PlayerInputBridge.sneakSlowDownMultiplier = null;
         PlayerInputBridge.stopMovement = false;
         return;
      }

      // ---- strict-yaw direction-change delay (reference lines 1561-1565)
      if (this.strictYaw.getValue() && (!this.ignoreStartDelayAfterDirectionChangeAtBlockClutch.getValue() || !this.isBlockClutching())) {
         if (this.startDelayAfterDirectionChange.getMaxValue() > 0.0 && (this.directionChangePending || this.ticksSinceDirectionChange <= this.postDirectionChangeSneakTicks)) {
            sneaking = true;
         }
      }

      if (this.hasPlacedFirstBlock) {
         this.ticksSinceFirstPlace++;
      }

      // ---- rotation sneak/stop (reference lines 1598-1608)
      RotationController controller = ClientManagers.rotationController;
      if (Math.abs(controller.getPreviousRotation().yaw - controller.getLastTickRotation().yaw) > 1.5
         || Math.abs(controller.getCurrentRotation().yaw - controller.getPreviousRotation().yaw) > 1.5) {
         if (this.sneakAtRotation.getValue()) {
            sneaking = true;
         }
         if (this.stopAtRotation.getValue()) {
            stopMovement = true;
         }
      }

      // ---- hover (reference lines 1610-1613)
      if (this.hover.getValue() && !this.hoverJumpStarted && this.mc.player.onGround()) {
         jumping = true;
         this.hoverJumpStarted = true;
      }

      // ---- intave penalty (reference 2016-2022): always 0 in the
      // reference (see Intave14TimeBlockPlaceCheck) — kept for parity
      if (this.intaveBlockPlacePenalty > 0.0) {
         if (this.mc.player.onGround()) {
            sneaking = true;
         }
         stopMovement = this.intaveBlockPlacePenalty > 22.5;
      }

      // ---- tower input suppression (reference lines 1647-1653)
      if (this.targetBlockPos != null
         && (this.towerWhileMoving.getValue() && jumpKeyDown || this.isStationaryTowering())
         && !this.towerMode.getSelectedValue().equals("Intave1")
         && !this.towerMode.getSelectedValue().equals("Intave2")
         && !this.towerMode.getSelectedValue().equals("Legit")) {
         jumping = false;
         suppressJump = true;
      }

      // ---- sneak/stop when out of blocks (reference lines 1655-1669)
      boolean hasBlocks = BlockUtil.isValidScaffoldBlock(this.mc.player.getMainHandItem())
         || this.getSelectedBlockSlot() >= 0 && !this.silentMode.getSelectedValue().equals("None");
      BlockPos belowHalf = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ());
      if (this.sneakNoBlocks.getValue()) {
         if (!hasBlocks && this.mc.player.onGround() && !BlockUtil.isFullBlock(belowHalf)) {
            sneaking = true;
         }
      }
      if (this.stopNoBlocks.getValue() && !hasBlocks) {
         stopMovement = true;
      }

      // ---- sneak slowdown multiplier (reference lines 1671-1674)
      if (this.sneak.getValue()) {
         sneakMultiplier = (float) this.sneakSlowDown.getValue();
      }
      // ---- intave-fast sneak (reference lines 1676-1680)
      if (this.isIntaveFastSneakActive()) {
         sneaking = true;
         sneakMultiplier = 1.0F;
      }

      // ---- stopAtStart (reference lines 1702-1707)
      if (this.stopAtStart.getValue() && !this.enableTimer.reached(this.stopAtStartDelayMs)) {
         stopMovement = true;
      }

      // ---- jump settings (reference lines 1709-1722)
      if (this.jump.getValue()) {
         if (this.jumpOnlyWhileSpacePressed.getValue() && moving) {
            jumping = false;
            suppressJump = true;
         } else {
            int interval = RotationUtil.isNearCardinalYaw(this.computeBaseBridgeYaw())
               ? this.jumpAfterXBlocksForward.getLastIntValue() : this.jumpAfterXBlocksDiagonal.getLastIntValue();
            if (this.blocksPlacedSinceJump >= interval && (!this.jumpOnlyWhileSpacePressed.getValue() || jumpKeyDown)) {
               this.blocksPlacedSinceJump = 0;
               this.jumpAfterXBlocksForward.nextValue();
               this.jumpAfterXBlocksDiagonal.nextValue();
               jumping = true;
            }
         }
      }

      // ---- ADHS sneak patterns (reference lines 1806-1821)
      if (!this.adhsMode.getSelectedValue().equals("None")) {
         if (this.mc.player.hasEffect(MobEffects.SPEED)) {
            net.minecraft.world.effect.MobEffectInstance effect = this.mc.player.getEffect(MobEffects.SPEED);
            if (effect != null && this.mc.player.tickCount % (3 + effect.getAmplifier()) != 0) {
               sneaking = true;
            }
         } else if (this.adhsMode.getSelectedValue().equals("ADS")) {
            if (this.mc.player.tickCount % 3 == 0 || this.mc.player.tickCount % 4 == 0) {
               sneaking = true;
            }
         } else if (this.adhsMode.getSelectedValue().equals("ADHS") && this.mc.player.tickCount % 2 == 0) {
            sneaking = true;
         }
      }

      // ---- full sneak system (reference lines 1724-1804)
      if (this.sneak.getValue()) {
         boolean nearCardinalYaw = RotationUtil.isNearCardinalYaw(this.computeBaseBridgeYaw());
         if (this.timeJumpForOneStackForward.getValue() && jumpKeyDown && nearCardinalYaw && moving && !this.isStationaryTowering()) {
            if ((BlockUtil.isAirBlock(belowHalf) || !this.hasPlacedFirstBlock) && this.mc.player.onGround()) {
               jumping = true;
               sneaking = true;
            } else {
               jumping = false;
               suppressJump = true;
            }
         }

         boolean isCardinalStrafing = nearCardinalYaw && this.isStrafeActive()
            ? RotationUtil.isNearCardinalYaw(controller.getPreviousRotation().yaw - this.strafeYawOffset)
            : RotationUtil.isNearCardinalYaw(controller.getPreviousRotation().yaw);
         boolean allowedToSneak = (jumpKeyDown && !this.sameY.getValue() || this.sameY.getValue() && this.rightClickHeldOnGround)
            && !this.isStationaryTowering() && this.hotbarBlockCount > 0;
         if (allowedToSneak) {
            if (this.offGroundTicks == 0) {
               if (this.oneStackDiagonal.getValue()) {
                  this.minOffGroundSneakDiagonal = DefaultRandomGenerator.instance.nextInt(
                     this.minOffGroundSneakTickDiagonal.getMinValue(), this.maxOffGroundSneakTickDiagonal.getMinValue());
                  this.maxOffGroundSneakDiagonal = DefaultRandomGenerator.instance.nextInt(
                     this.minOffGroundSneakTickDiagonal.getMaxValue(), this.maxOffGroundSneakTickDiagonal.getMaxValue());
               }
               if (this.oneStackForward.getValue()) {
                  this.minOffGroundSneakForward = DefaultRandomGenerator.instance.nextInt(
                     this.minOffGroundSneakTickForward.getMinValue(), this.maxOffGroundSneakTickForward.getMinValue());
                  this.maxOffGroundSneakForward = DefaultRandomGenerator.instance.nextInt(
                     this.minOffGroundSneakTickForward.getMaxValue(), this.maxOffGroundSneakTickForward.getMaxValue());
               }
            }
            if (this.oneStackDiagonal.getValue() && !isCardinalStrafing
               && this.offGroundTicks >= this.minOffGroundSneakDiagonal && this.offGroundTicks < this.maxOffGroundSneakDiagonal) {
               sneaking = true;
            }
            if (this.oneStackForward.getValue() && isCardinalStrafing
               && this.offGroundTicks >= this.minOffGroundSneakForward && this.offGroundTicks < this.maxOffGroundSneakForward) {
               sneaking = true;
            }
         }

         if (!jumpKeyDown
            && (!this.sameYBlockJumpActive || !this.sameYBlock.getValue())
            && (this.sneakHoldTicks < this.sneakTicks.getLastIntValue() - 1
               || !this.isOverSupportBlock && (isCardinalStrafing ? this.blocksSinceLastSneak >= this.sneakIntervalBlocksForward : this.blocksSinceLastSneak >= this.sneakIntervalBlocksDiagonal))) {
            sneaking = true;
            this.sneakingOnGroundForEdge = this.mc.player.onGround();
         }

         this.blocksSinceLastSneak = this.placedBlocksSinceSneak;
         this.sneakHoldTicks++;
         if (sneaking && !this.wasSneakingLastTick) {
            this.sneakHoldTicks = 0;
            this.blocksSinceLastSneak = 0;
            this.placedBlocksSinceSneak = 0;
            this.sneakTicks.nextValue();
            this.sneakIntervalBlocksForward = DefaultRandomGenerator.instance.nextInt(
               this.sneakBlocksForward.getMinValue(), this.sneakBlocksForward.getMaxValue());
            this.sneakIntervalBlocksDiagonal = DefaultRandomGenerator.instance.nextInt(
               this.sneakBlocksDiagonal.getMinValue(), this.sneakBlocksDiagonal.getMaxValue());
         }
         if (!sneaking && this.wasSneakingLastTick) {
            this.sneakEdgeExpandDist = -DefaultRandomGenerator.instance.nextDouble(
               this.startSneakDistToBlock.getMinValue(), this.startSneakDistToBlock.getMaxValue());
         }
         this.wasSneakingLastTick = sneaking;
      }

      // ---- moonwalk strafe (reference lines 1823-1893): force the strafe
      // impulse off-center around the target block middle
      int forcedStrafe = 0;   // -1 left, +1 right, 0 none
      if (this.moonWalk.getValue() && (!this.onlyOnGround.getValue() || this.mc.player.onGround())
         && this.targetBlockPos != null && !jumpKeyDown && moving
         && RotationUtil.isNearCardinalYaw(controller.getPreviousRotation().yaw)
         && (!this.sneakingOnGroundForEdge || !this.stopClickingAtSneaking.getValue())) {
         Direction horizontalFacing = Direction.fromYRot(controller.getPreviousRotation().yaw);
         boolean overBlock = false;
         for (net.minecraft.world.phys.shapes.VoxelShape shape : this.mc.level.getCollisions(this.mc.player, this.mc.player.getBoundingBox().move(0.0, -1.0, 0.0))) {
            net.minecraft.world.phys.AABB shrunk = this.mc.player.getBoundingBox().inflate(-0.3, 0.0, -0.3).move(0.0, -1.0, 0.0);
            net.minecraft.world.phys.AABB support = shape.bounds().inflate(
               horizontalFacing.getAxis() == Direction.Axis.X ? this.moonWalkEdgeExpandDist : 0.0,
               0.0,
               horizontalFacing.getAxis() == Direction.Axis.Z ? this.moonWalkEdgeExpandDist : 0.0);
            if (shrunk.intersects(support)) {
               overBlock = true;
               break;
            }
         }
         if (!overBlock && this.wasOverMoonWalkBlock) {
            this.moonWalkTicks = 0;
            this.minMoonwalkTicks.nextValue();
         }
         this.wasOverMoonWalkBlock = overBlock;
         this.moonWalkTicks++;
         double middle = this.moonWalkMiddle.getLastValue();
         double wideness = this.moonWalkWideness.getLastValue();
         if (!overBlock || this.ticksSinceLastPlace <= this.postPlacementStrafeTicks.getLastIntValue()
            || this.moonWalkTicks <= this.minMoonwalkTicks.getLastIntValue()) {
            switch (horizontalFacing) {
               case EAST -> {
                  if (this.targetBlockPos.getZ() + middle - wideness > this.mc.player.getZ()) {
                     this.setMoonWalkLeftStrafe();
                  } else if (this.targetBlockPos.getZ() + middle + wideness < this.mc.player.getZ()) {
                     this.setMoonWalkRightStrafe();
                  }
               }
               case WEST -> {
                  if (this.targetBlockPos.getZ() + middle + wideness < this.mc.player.getZ()) {
                     this.setMoonWalkLeftStrafe();
                  } else if (this.targetBlockPos.getZ() + middle - wideness > this.mc.player.getZ()) {
                     this.setMoonWalkRightStrafe();
                  }
               }
               case SOUTH -> {
                  if (this.targetBlockPos.getX() + middle + wideness < this.mc.player.getX()) {
                     this.setMoonWalkLeftStrafe();
                  } else if (this.targetBlockPos.getX() + middle - wideness > this.mc.player.getX()) {
                     this.setMoonWalkRightStrafe();
                  }
               }
               case NORTH -> {
                  if (this.targetBlockPos.getX() + middle - wideness > this.mc.player.getX()) {
                     this.setMoonWalkLeftStrafe();
                  } else if (this.targetBlockPos.getX() + middle + wideness < this.mc.player.getX()) {
                     this.setMoonWalkRightStrafe();
                  }
               }
               default -> {
               }
            }
            // applyMoonWalkStrafe: strafe impulse with direction-change delay
            this.moonWalkDirChangeTicks++;
            if (this.lastAppliedStrafeInput != 0 && this.moonWalkStrafeDir != 0 && this.lastAppliedStrafeInput != this.moonWalkStrafeDir) {
               this.moonWalkDirChangeTicks = 0;
               this.directionChangeDelay.nextValue();
            }
            if (this.moonWalkDirChangeTicks >= this.directionChangeDelay.getLastIntValue()) {
               forcedStrafe = this.moonWalkStrafeDir;
            }
         }
      }

      if (this.intave.getValue() && this.intaveSafe.getValue()) {
         this.intave14TimeBlockPlaceCheck.onSneakInput(sneaking);
         if (jumping && this.mc.player.onGround()) {
            this.intave14TimeBlockPlaceCheck.onMoveUpdate();
         }
      }

      // publish to the bridge — the reference event only ever turned
      // sneak/jump ON or OFF explicitly; absent requests left the player's
      // own key state alone (three-state override)
      PlayerInputBridge.forcedSneak = sneaking ? Boolean.TRUE : null;
      PlayerInputBridge.forcedJump = jumping ? Boolean.TRUE : suppressJump ? Boolean.FALSE : null;
      PlayerInputBridge.sneakSlowDownMultiplier = sneakMultiplier >= 0.0F ? sneakMultiplier : null;
      PlayerInputBridge.stopMovement = stopMovement;
      this.lastAppliedStrafeInput = keys.forward() || keys.backward() ? (keys.forward() ? 1 : -1)
         : (keys.left() || keys.right() ? (keys.left() ? 1 : -1) : 0);
      if (forcedStrafe != 0 && !stopMovement) {
         // moonwalk: rotate the impulse into the strafe axis
         PlayerInputBridge.stopMovement = false;
         applyMoonWalkImpulse(forcedStrafe);
      }
   }

   /**
    * Applies the moonwalk strafe impulse by recombining the current keys
    * around the dominant movement axis (reference applyMoonWalkStrafe set
    * moveStrafe/moveForward through the 1.8.9 input event).
    */
   private void applyMoonWalkImpulse(int strafeDir) {
      if (this.mc.player == null || this.mc.player.input == null) {
         return;
      }
      net.minecraft.world.entity.player.Input keys = this.mc.player.input.keyPresses;
      boolean forward = keys.forward();
      boolean backward = keys.backward();
      boolean left = keys.left();
      boolean right = keys.right();
      if (forward || backward) {
         // walking along the forward axis -> add strafe
         net.minecraft.world.entity.player.Input moonwalkKeys = new net.minecraft.world.entity.player.Input(
            forward, backward, strafeDir > 0, strafeDir < 0, keys.jump(), keys.shift(), keys.sprint());
         PlayerInputBridge.pendingKeyOverride = moonwalkKeys;
      } else if (left || right) {
         net.minecraft.world.entity.player.Input moonwalkKeys = new net.minecraft.world.entity.player.Input(
            strafeDir > 0, strafeDir < 0, left, right, keys.jump(), keys.shift(), keys.sprint());
         PlayerInputBridge.pendingKeyOverride = moonwalkKeys;
      }
   }

   private void setMoonWalkLeftStrafe() {
      net.minecraft.world.entity.player.Input keys = this.mc.player.input.keyPresses;
      if (keys.forward() || keys.backward()) {
         this.moonWalkStrafeDir = keys.forward() ? 1 : -1;
      } else if (keys.left() || keys.right()) {
         this.moonWalkStrafeDir = keys.left() ? -1 : 1;
      }
      if (this.lastMoonWalkSide == 2) {
         this.moonWalkWideness.nextValue();
         if (this.moonWalkMiddleRecalcCounter.hasReached(this.delayToRecalculateMiddle.getLastIntValue())) {
            this.moonWalkMiddle.nextValue();
            this.delayToRecalculateMiddle.nextValue();
            this.moonWalkMiddleRecalcCounter.reset();
         }
      }
      this.lastMoonWalkSide = 1;
   }

   private void setMoonWalkRightStrafe() {
      net.minecraft.world.entity.player.Input keys = this.mc.player.input.keyPresses;
      if (keys.forward() || keys.backward()) {
         this.moonWalkStrafeDir = keys.forward() ? -1 : 1;
      } else if (keys.left() || keys.right()) {
         this.moonWalkStrafeDir = keys.left() ? 1 : -1;
      }
      if (this.lastMoonWalkSide == 1) {
         this.moonWalkWideness.nextValue();
         if (this.moonWalkMiddleRecalcCounter.hasReached(this.delayToRecalculateMiddle.getLastIntValue())) {
            this.moonWalkMiddle.nextValue();
            this.delayToRecalculateMiddle.nextValue();
            this.moonWalkMiddleRecalcCounter.reset();
         }
      }
      this.lastMoonWalkSide = 2;
   }

   // ------------------------------------------------------------------
   // Sprint / SafeWalk bridges
   // ------------------------------------------------------------------

   private void updateSprintBridge() {
      if (this.mc.player == null || this.waitingForStartEdge || !this.canRunScaffoldInCurrentScreen()) {
         SprintBridge.forceSprint = false;
         SprintBridge.suppressSprint = false;
         return;
      }
      // reference onSprint: sprintKeyDown(!None) + forceSprint(AllDirection && moving)
      // + onMotionSprint(AllDirectionMotion)
      boolean moving = net.augustusnextgen.utils.MoveUtil.isMoving();
      String modeValue = this.mode.getSelectedValue();
      SprintBridge.suppressSprint = modeValue.equals("None");
      SprintBridge.forceSprint = (modeValue.equals("AllDirection") || modeValue.equals("AllDirectionMotion")) && moving;
      if (this.mc.player.isSprinting()) {
         this.intave14TimeBlockPlaceCheck.onSprintActive();
      }
   }

   private void updateSafeWalkBridge() {
      if (this.mc.player == null || this.waitingForStartEdge) {
         SafeWalkBridge.forceSafeWalk = false;
         SafeWalkBridge.disableSneakSafeWalk = false;
         return;
      }
      // reference onPreSafeWalk
      boolean removeSneakStop = this.removeSneakStop.getValue() || this.isIntaveFastSneakActive();
      if (removeSneakStop && this.sneakNoBlocks.getValue()) {
         ItemStack held = this.mc.player.getMainHandItem();
         BlockPos belowHalf = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ());
         if (BlockUtil.isValidScaffoldBlock(held) || BlockUtil.isFullBlock(belowHalf)) {
            SafeWalkBridge.disableSneakSafeWalk = true;
         }
      } else {
         SafeWalkBridge.disableSneakSafeWalk = false;
      }

      if (this.safeWalk.getValue()
         && (this.safeWalkAir.getValue() || this.mc.player.onGround())
         && (!this.safeWalkOnlyDiagonal.getValue() || !RotationUtil.isNearCardinalYaw(ClientManagers.rotationController.getPreviousRotation().yaw))) {
         SafeWalkBridge.forceSafeWalk = true;
         SafeWalkBridge.disableSneakSafeWalk = false;
      } else {
         SafeWalkBridge.forceSafeWalk = false;
      }

      if (this.safeWalkNoBlocks.getValue()) {
         if (!BlockUtil.isValidScaffoldBlock(this.mc.player.getMainHandItem()) && this.getSelectedBlockSlot() < 0 && !this.firstSilentSwitchPending) {
            SafeWalkBridge.forceSafeWalk = true;
            SafeWalkBridge.disableSneakSafeWalk = false;
         }
      }
   }

   // ------------------------------------------------------------------
   // Tower modes (reference onPreUpdate tower section)
   // ------------------------------------------------------------------

   private void applyTowerModes() {
      if (this.mc.player == null || this.waitingForStartEdge) {
         return;
      }
      if (!this.canRunScaffoldInCurrentScreen() || this.targetBlockPos == null) {
         return;
      }
      boolean towerActive = (this.towerWhileMoving.getValue() && this.mc.options.keyJump.isDown()) || this.isStationaryTowering();
      if (!towerActive || !BlockUtil.isValidScaffoldBlock(this.mc.player.getMainHandItem())) {
         return;
      }
      Vec3 motion = this.mc.player.getDeltaMovement();
      switch (this.towerMode.getSelectedValue()) {
         case "Intave1" -> {
            if (this.mc.player.onGround()) {
               this.mc.player.setDeltaMovement(motion.x, 0.405, motion.z);
            }
            if (this.offGroundTicks == 5) {
               this.mc.player.setDeltaMovement(motion.x, (motion.y - 0.08) * 0.98F, motion.z);
            }
         }
         case "Intave2" -> {
            if (this.mc.player.onGround()) {
               this.mc.player.setDeltaMovement(motion.x, 0.405, motion.z);
            }
            if (this.offGroundTicks == 5) {
               float factor = DefaultRandomGenerator.instance.nextFloat(0.9908900590734863, 0.9909900590734863);
               this.mc.player.setDeltaMovement(motion.x, (motion.y - 0.08) * factor, motion.z);
            }
         }
         case "NCP" -> {
            if (this.mc.player.onGround()) {
               this.mc.player.jumpFromGround();
               this.ncpTowerStartY = this.mc.player.getY();
            } else if (this.mc.player.getY() > this.ncpTowerStartY + 1.0) {
               this.mc.player.setDeltaMovement(motion.x, -0.1, motion.z);
            }
         }
         case "Verus" -> {
            if (this.mc.player.tickCount % 2 == 0) {
               this.mc.player.jumpFromGround();
            }
         }
         case "ConstantMotion" -> this.mc.player.setDeltaMovement(motion.x, this.constantMotion.getValue(), motion.z);
         case "Jump" -> {
            if (this.mc.player.onGround()) {
               this.mc.player.setDeltaMovement(motion.x, this.jumpMotion.getValue(), motion.z);
            }
         }
         case "NCPFast" -> {
            if (this.offGroundTicks <= 1) {
               this.offGroundTicks = 0;
               if (this.mc.player.tickCount % 3 == 0) {
                  this.mc.player.setDeltaMovement(motion.x, 0.4196, motion.z);
               }
            }
         }
         case "Watchdog" -> {
            if (!this.mc.options.keyUp.isDown()) {
               net.augustusnextgen.utils.MoveUtil.setSpeed(0.0F);
               this.watchdogTowerTick = 0;
            } else {
               this.watchdogTowerTick++;
               if (this.mc.player.onGround()) {
                  this.watchdogTowerTick = 0;
               }
               this.mc.player.setDeltaMovement(motion.x, 0.41965, motion.z);
               net.augustusnextgen.utils.MoveUtil.setSpeed(0.241F, false);
               double posY = this.mc.player.getY();
               if (this.watchdogTowerTick == 1) {
                  this.mc.player.setDeltaMovement(motion.x, 0.33, motion.z);
               } else if (this.watchdogTowerTick == 2) {
                  this.mc.player.setDeltaMovement(motion.x, 1.0 - posY % 1.0, motion.z);
               } else if (this.watchdogTowerTick >= 3) {
                  this.watchdogTowerTick = 0;
               }
            }
         }
         default -> {
         }
      }
   }

   // ------------------------------------------------------------------
   // Rotation logic (ported 1:1 from the reference)
   // ------------------------------------------------------------------

   private float getMovementYaw() {
      return this.applyMovementYawOffset(ClientManagers.rotationController.getRealRotation().yaw);
   }

   /** Reference applyMovementYawOffset + the keybind branches. */
   private float applyMovementYawOffset(float yaw) {
      if (this.mc.player == null || !this.rotateWithMovement.getValue()) {
         return yaw;
      }
      boolean forward = this.mc.options.keyUp.isDown();
      boolean left = this.mc.options.keyLeft.isDown();
      boolean right = this.mc.options.keyRight.isDown();
      if (forward) {
         if (!this.rotateWithMovementOnlyOrthogonal.getValue()) {
            if (left) {
               yaw -= 45.0F;
            } else if (right) {
               yaw += 45.0F;
            }
         }
      } else if (left && !right) {
         yaw -= 90.0F;
      } else if (right && !left) {
         yaw += 90.0F;
      }
      return yaw;
   }

   /** Reference applyStrictYaw: snap near-cardinal yaws onto the cardinal grid with the configured error factor. */
   private float applyStrictYaw(float yaw, boolean forRotation) {
      float wrapped = Mth.wrapDegrees(yaw);
      float incorrect = (float) this.strictYawIncorrectFactor.nextValue();
      if (wrapped > 90.0F - incorrect && wrapped < 90.0F + incorrect) {
         return forRotation ? 90.0F : wrapped;
      }
      if (wrapped > -90.0F - incorrect && wrapped < -90.0F + incorrect) {
         return forRotation ? -90.0F : wrapped;
      }
      if (wrapped > 180.0F - incorrect || wrapped < -180.0F + incorrect) {
         return forRotation ? 180.0F : wrapped;
      }
      if (wrapped > -incorrect && wrapped < incorrect) {
         return forRotation ? 0.0F : wrapped;
      }
      return yaw;
   }

   private float computeBaseBridgeYaw() {
      RotationController controller = ClientManagers.rotationController;
      float yaw = this.applyMovementYawOffset(controller.getRealRotation().yaw);
      yaw = this.applyStrictYaw(yaw, true);
      if (this.isTellyBridgeEnabled() && !this.mc.player.onGround()) {
         yaw = this.cachedStrictRotationYaw;
      } else {
         this.cachedStrictRotationYaw = yaw;
      }

      // Improve: face the predicted next position when the strict yaw is too
      // far off it (hurt-time only, reference lines 2419-2432).
      if (this.shouldImproveRotation() && net.augustusnextgen.utils.MoveUtil.hasHorizontalMotion()) {
         double nextX = this.mc.player.getX() + this.mc.player.getDeltaMovement().x;
         double nextZ = this.mc.player.getZ() + this.mc.player.getDeltaMovement().z;
         Rotation previous = controller.getPreviousRotation();
         Rotation toNext = RotationUtil.getRotationsToPos(nextX, this.mc.player.getY(), nextZ, previous, 180.0F, 180.0F, false);
         if (Math.abs(RotationUtil.shortestSignedAngleDelta(Mth.wrapDegrees(toNext.yaw), Mth.wrapDegrees(yaw))) > 12.0
            && !this.moonWalk.getValue() && this.mc.player.hurtTime != 0 || this.mc.player.hurtTime != 0) {
            yaw = toNext.yaw;
         }
      }

      String flick = this.flickMode.getSelectedValue();
      if (this.isTellyBridgeEnabled()) {
         if (this.shouldRotateBackwardInTelly()) {
            yaw -= 180.0F;
         }
      } else if (flick.equals("Jump")) {
         if (!this.mc.player.onGround()) {
            if (this.offGroundTicks != 1 && PlayerUtil.predictPlayerPosition(0, this.mc.player)[9] != 1.0) {
               yaw -= 180.0F;
            } else {
               yaw -= 160.0F;
            }
         }
      } else if (flick.equals("Simple")) {
         if (this.isAtBlockEdge()) {
            yaw -= 180.0F;
         }
      } else {
         yaw -= 180.0F;
      }

      if (this.reduceYawRotation.getValue() && net.augustusnextgen.utils.MoveUtil.isMoving()) {
         if (this.enableTimer.reached(500L)) {
            if (Math.abs(this.lastTargetYaw - yaw) < 25.0F) {
               yaw = this.lastTargetYaw;
            } else {
               this.lastTargetYaw = yaw;
            }
            return yaw;
         }
      }

      this.lastTargetYaw = yaw;
      return yaw;
   }

   private boolean shouldImproveRotation() {
      return this.improve.getValue() && (!this.improveOnlyAtClutch.getValue() || this.isImproveClutchConditionMet());
   }

   private boolean isTellyBridgeEnabled() {
      return this.autoJump.getValue() && this.sameY.getValue() && this.tellyBridge.getValue();
   }

   private boolean shouldRotateBackwardInTelly() {
      return !(!this.mc.player.onGround() && this.offGroundTicks < 1
         || this.mc.player.onGround() && PlayerUtil.predictPlayerPosition(0, this.mc.player)[9] == 1.0
            && net.augustusnextgen.utils.MoveUtil.hasHorizontalMotion());
   }

   private boolean isStrafeActive() {
      return this.strafe.getValue() && (this.mc.options.keyJump.isDown() || !this.strafeOnlyWhileJump.getValue());
   }

   private boolean shouldApplyStrafeYaw(float yaw) {
      return this.isStrafeActive() && RotationUtil.isNearCardinalYaw(yaw) && this.targetBlockPos != null;
   }

   /** Reference computeTargetRotation. */
   private net.augustusnextgen.utils.TuplePair computeTargetRotation() {
      RotationController controller = ClientManagers.rotationController;
      Rotation previous = controller.getPreviousRotation();
      float yaw = this.computeBaseBridgeYaw();
      boolean applyStrafeYaw = this.shouldApplyStrafeYaw(yaw);
      String flick = this.flickMode.getSelectedValue();
      boolean flickActive;
      if (this.isTellyBridgeEnabled()) {
         flickActive = this.shouldRotateBackwardInTelly();
      } else if (!flick.equals("None")) {
         if (flick.equals("Jump")) {
            flickActive = !this.mc.player.onGround();
         } else {
            flickActive = this.flickUserStrafeSettingForForwardLooking.getValue() || this.isAtBlockEdge();
         }
      } else {
         flickActive = true;
      }

      if (applyStrafeYaw && flickActive && this.targetBlockPos != null) {
         float strafeOffset = this.strafeYawOffset;
         double highBound;
         double lowBound;
         if (this.initialStrafeDirectionPending) {
            highBound = 0.5;
            lowBound = 0.5;
         } else if (Math.abs(this.strafeYawOffset) <= 22.5) {
            double width = Mth.clamp(this.strafeWidth.nextValue(), 0.0, 0.5);
            highBound = 0.5 + width;
            lowBound = 0.5 - width;
         } else {
            double width = Mth.clamp(MathStatisticsUtil.lawOfSinesSide(
               MathStatisticsUtil.angleBetweenDegrees(
                  RotationUtil.getVectorForRotation(80.0F, 0.0F),
                  RotationUtil.getVectorForRotation(80.0F, this.strafeYawOffset)), 90.0, 1.6) - 0.05, 0.0, 0.5);
            highBound = 0.5 + width;
            lowBound = 0.5 - width;
         }

         if (this.initialStrafeDirectionPending || this.correctRotationWhileBuilding.getValue()) {
            if (flick.equals("Simple") && !this.isAtBlockEdge()) {
               // reference skipped the correction in this state
            } else {
               Direction facing = Direction.fromYRot(yaw - 180.0F);
               switch (facing) {
                  case EAST -> {
                     if (this.mc.player.getZ() > this.targetBlockPos.getZ() + highBound && strafeOffset > 0.0F) {
                        this.strafeYawOffset = (float) -Math.max(1.0, this.strafeDegree.nextValue());
                     } else if (this.mc.player.getZ() < this.targetBlockPos.getZ() + lowBound && strafeOffset < 0.0F) {
                        this.strafeYawOffset = (float) Math.max(1.0, this.strafeDegree.nextValue());
                     }
                  }
                  case WEST -> {
                     if (this.mc.player.getZ() > this.targetBlockPos.getZ() + highBound && strafeOffset < 0.0F) {
                        this.strafeYawOffset = (float) Math.max(1.0, this.strafeDegree.nextValue());
                     } else if (this.mc.player.getZ() < this.targetBlockPos.getZ() + lowBound && strafeOffset > 0.0F) {
                        this.strafeYawOffset = -((float) Math.max(1.0, this.strafeDegree.nextValue()));
                     }
                  }
                  case SOUTH -> {
                     if (this.mc.player.getX() > this.targetBlockPos.getX() + highBound && strafeOffset < 0.0F) {
                        this.strafeYawOffset = (float) Math.max(1.0, this.strafeDegree.nextValue());
                     } else if (this.mc.player.getX() < this.targetBlockPos.getX() + lowBound && strafeOffset > 0.0F) {
                        this.strafeYawOffset = -((float) Math.max(1.0, this.strafeDegree.nextValue()));
                     }
                  }
                  case NORTH -> {
                     if (this.mc.player.getX() > this.targetBlockPos.getX() + highBound && strafeOffset > 0.0F) {
                        this.strafeYawOffset = -((float) Math.max(1.0, this.strafeDegree.nextValue()));
                     } else if (this.mc.player.getX() < this.targetBlockPos.getX() + lowBound && strafeOffset < 0.0F) {
                        this.strafeYawOffset = (float) Math.max(1.0, this.strafeDegree.nextValue());
                     }
                  }
                  default -> {
                  }
               }
            }
         }

         this.initialStrafeDirectionPending = false;
         boolean invert = Math.abs(this.strafeYawOffset) > 22.5;
         if (flick.equals("Simple") && this.flickUserStrafeSettingForForwardLooking.getValue() && !this.isAtBlockEdge()) {
            invert = !invert;
         }
         yaw = invert ? yaw - this.strafeYawOffset : yaw + this.strafeYawOffset;
      }

      if (flick.equals("Jump")) {
         yaw += this.mc.player.tickCount % 2 == 0 ? 1 : 0;
      }

      if (this.randomizeYaw.getValue() && (this.getYawRandomizeChance() > 0.0 || this.yawRandomizationTriggered)) {
         yaw += this.computeYawRandomOffset(this.yawRandomizationTriggered);
      }

      float pitch = previous.pitch;
      if (pitch > 75.0F) {
         this.keepInitialPitch = false;
      }
      if (net.augustusnextgen.utils.MoveUtil.isMoving()) {
         if (!(this.enableTimer.reached(200L) && this.keepInitialPitch)) {
            pitch = 80.34F;
         }
      } else {
         pitch = 80.34F;
      }

      if (this.fastBridge.getValue() && !this.fastBridgeResetting) {
         yaw = previous.yaw;
      }

      if (this.targetBlockPos == null) {
         return new net.augustusnextgen.utils.TuplePair(new Rotation(yaw, pitch), Boolean.TRUE);
      }

      net.minecraft.world.level.block.state.BlockState targetState = this.mc.level.getBlockState(this.targetBlockPos);
      net.minecraft.world.phys.shapes.VoxelShape shape = targetState.getShape(this.mc.level, this.targetBlockPos);
      // reference read the 1.8.9 block bounds (min/max X/Y/Z); the modern
      // equivalent reads the block's outline shape extents
      double boundsMinX = this.targetBlockPos.getX() + shape.min(net.minecraft.core.Direction.Axis.X);
      double boundsMaxX = this.targetBlockPos.getX() + shape.max(net.minecraft.core.Direction.Axis.X);
      double boundsMaxY = this.targetBlockPos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
      double boundsMinZ = this.targetBlockPos.getZ() + shape.min(net.minecraft.core.Direction.Axis.Z);
      double boundsMaxZ = this.targetBlockPos.getZ() + shape.max(net.minecraft.core.Direction.Axis.Z);

      // Improve clamp: keep the strict yaw within the target block bounds
      if (this.shouldImproveRotation() && !(flick.equals("Simple") && !this.isAtBlockEdge())) {
         if (!this.isTellyBridgeEnabled() || this.shouldRotateBackwardInTelly()) {
            float stepped = RotationUtil.updateAngle(previous.yaw, yaw, 180.0F);
            ArrayList<Float> corners = new ArrayList<>();
            corners.add(RotationUtil.getRotationsToPos(boundsMinX, boundsMaxY, boundsMinZ, previous, 180.0F, 180.0F, false).yaw);
            corners.add(RotationUtil.getRotationsToPos(boundsMinX, boundsMaxY, boundsMaxZ, previous, 180.0F, 180.0F, false).yaw);
            corners.add(RotationUtil.getRotationsToPos(boundsMaxX, boundsMaxY, boundsMinZ, previous, 180.0F, 180.0F, false).yaw);
            corners.add(RotationUtil.getRotationsToPos(boundsMaxX, boundsMaxY, boundsMaxZ, previous, 180.0F, 180.0F, false).yaw);
            corners.sort(Comparator.naturalOrder());
            yaw = Mth.clamp(stepped, corners.get(0) + 0.5F, corners.get(corners.size() - 1) - 0.5F);
            this.lastTargetYaw = applyStrafeYaw ? yaw - this.strafeYawOffset : yaw;
         }
      }

      if (this.isStationaryTowering()) {
         Vec3 eyes = this.mc.player.getEyePosition();
         double eyeX = Mth.clamp(eyes.x, boundsMinX, boundsMaxX);
         double eyeY = Mth.clamp(eyes.y, this.targetBlockPos.getY(), boundsMaxY - 0.02);
         double eyeZ = Mth.clamp(eyes.z, boundsMinZ, boundsMaxZ);
         Rotation toBlock = RotationUtil.getRotationsToPos(eyeX, eyeY, eyeZ, previous, 180.0F, 180.0F, false);
         BlockPos playerColumn = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 1.0, this.mc.player.getZ());
         if (playerColumn.getX() == this.targetBlockPos.getX() && playerColumn.getZ() == this.targetBlockPos.getZ()) {
            // reference equalsXZ: keep the strict yaw when directly over the target column
            toBlock.yaw = yaw;
         }
         toBlock = RotationUtil.applyGcdFix(toBlock, previous);
         return new net.augustusnextgen.utils.TuplePair(toBlock, Boolean.TRUE);
      }

      if (RotationUtil.isNearCardinalYaw(yaw)) {
         if (this.staticPitchBool.getValue() && (!this.mc.options.keyJump.isDown() || this.staticPitchAtJump.getValue())
            && !this.shouldIgnoreStaticPitchForClutch()) {
            if (!this.staticPitchRandomizeOnlyAtStart.getValue()) {
               this.staticPitch.nextValue();
            }
            Rotation rotation = new Rotation(yaw, (float) this.staticPitch.getLastValue());
            return new net.augustusnextgen.utils.TuplePair(this.applyMinimalMouseMovement(rotation), Boolean.TRUE);
         }
      } else if (this.staticPitchBoolDiagonal.getValue() && (!this.mc.options.keyJump.isDown() || this.staticPitchAtJumpDiagonal.getValue())
         && !this.shouldIgnoreDiagonalStaticPitchForClutch()) {
         if (!this.staticPitchRandomizeOnlyAtStartDiagonal.getValue()) {
            this.staticPitchDiagonal.nextValue();
         }
         Rotation rotation = new Rotation(yaw, (float) this.staticPitchDiagonal.getLastValue());
         return new net.augustusnextgen.utils.TuplePair(this.applyMinimalMouseMovement(rotation), Boolean.TRUE);
      }

      return this.fastBridge.getValue()
         ? new net.augustusnextgen.utils.TuplePair(
            new Rotation(yaw, RotationUtil.isNearCardinalYaw(ClientManagers.rotationController.getRealRotation().yaw) ? 75.83F : 76.5F), Boolean.TRUE)
         : new net.augustusnextgen.utils.TuplePair(new Rotation(yaw, pitch), Boolean.FALSE);
   }

   /** Reference applyMinimalMouseMovement: tiny GCD-snapped view wander around the static pitch. */
   private Rotation applyMinimalMouseMovement(Rotation rotation) {
      if (!this.minimalMouseMovement.getValue()) {
         this.minimalMousePitchOffset = 0.0F;
         this.minimalMouseYawOffset = 0.0F;
         return rotation;
      }
      RotationController controller = ClientManagers.rotationController;
      long interval = this.minimalMouseMoveIntervalMs;
      if (this.minimalMouseMoveTimer.reached(interval)
         && !BlockUtil.isAirBlock(BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ()))) {
         this.minimalMouseMoveCounter.increment();
         if (this.minimalMouseMoveCounter.hasReached(this.minimalMouseMoveDurationTicks)) {
            this.minimalMouseMoveIntervalMs = DefaultRandomGenerator.instance.nextInt(750, 1500);
            this.minimalMouseMoveDurationTicks = DefaultRandomGenerator.instance.nextInt(1, 2);
            this.minimalMouseMoveCounter.reset();
            this.minimalMouseMoveTimer.reset();
         }
         float yawJitter = DefaultRandomGenerator.instance.nextFloat(-0.2F, 0.2F);
         float pitchJitter = DefaultRandomGenerator.instance.nextFloat(-0.2F, 0.2F);
         if (this.minimalMouseYawOffset + yawJitter > 5.0F || this.minimalMouseYawOffset + yawJitter < -5.0F) {
            yawJitter *= -1.0F;
         }
         Rotation snapped = RotationUtil.applyGcdFix(
            rotation.yaw + this.minimalMouseYawOffset + yawJitter,
            rotation.pitch + this.minimalMousePitchOffset + pitchJitter,
            controller.getPreviousRotation());
         boolean nearCardinal = RotationUtil.isNearCardinalYaw(this.getMovementYaw());
         float minPitch = (float) (nearCardinal ? this.staticPitchDiagonal.getMinValue() : this.staticPitch.getMaxValue());
         float maxPitch = (float) (nearCardinal ? this.staticPitchDiagonal.getMaxValue() : this.staticPitch.getMaxValue());
         this.minimalMouseYawOffset += yawJitter;
         if (snapped.pitch >= maxPitch) {
            this.minimalMousePitchOffset -= pitchJitter;
            snapped = RotationUtil.applyGcdFix(rotation.yaw + this.minimalMouseYawOffset,
               Mth.clamp(rotation.pitch + this.minimalMousePitchOffset, minPitch, maxPitch), controller.getPreviousRotation());
         } else if (snapped.pitch <= minPitch) {
            this.minimalMousePitchOffset -= pitchJitter;
            snapped = RotationUtil.applyGcdFix(rotation.yaw + this.minimalMouseYawOffset,
               Mth.clamp(rotation.pitch + this.minimalMousePitchOffset, minPitch, maxPitch), controller.getPreviousRotation());
         } else {
            this.minimalMousePitchOffset += pitchJitter;
         }
         return snapped;
      }
      return new Rotation(rotation.yaw + this.minimalMouseYawOffset, rotation.pitch + this.minimalMousePitchOffset);
   }

   // ------------------------------------------------------------------
   // Standard rotation update (reference updateStandardRotation)
   // ------------------------------------------------------------------

   private boolean isBezierRotationModeActive() {
      return this.modeNew.getValue();
   }

   private RandomizedRangeSettings getActiveYawSpeed() {
      return this.isBlockClutching() && this.customBlockClutchRotationSpeeds.getValue() ? this.blockClutchYawSpeed : this.yawSpeed;
   }

   private RandomizedRangeSettings getActivePitchSpeed() {
      return this.isBlockClutching() && this.customBlockClutchRotationSpeeds.getValue() ? this.blockClutchPitchSpeed : this.pitchSpeed;
   }

   private RandomizedRangeSettings getActiveYawAcceleration() {
      return this.isBlockClutching() && this.customBlockClutchRotationSpeeds.getValue() ? this.blockClutchYawAcceleration : this.yawAcceleration;
   }

   private RandomizedRangeSettings getActivePitchAcceleration() {
      return this.isBlockClutching() && this.customBlockClutchRotationSpeeds.getValue() ? this.blockClutchPitchAcceleration : this.pitchAcceleration;
   }

   private float getActiveAimSpeed() {
      return (float) (this.isBlockClutching() && this.customBlockClutchRotationSpeeds.getValue()
         ? this.blockClutchAimSpeed.getValue() : this.aimSpeed.getValue());
   }

   private float rollActiveYawSpeed() {
      return (float) this.getActiveYawSpeed().nextValue();
   }

   private float rollActivePitchSpeed() {
      return (float) this.getActivePitchSpeed().nextValue();
   }

   private void updateStandardRotation() {
      RotationController controller = ClientManagers.rotationController;
      net.augustusnextgen.utils.TuplePair target = this.computeTargetRotation();
      Rotation first = (Rotation) target.getFirst();
      Rotation rotation;
      if (this.isBezierRotationModeActive()) {
         // reference ModeNew: bezier stepping (NextGen BezierRotationStepper)
         this.bezierRotationStepper.aimSpeed = this.getActiveAimSpeed() / 100.0F * 16.0F + 2.0F;
         this.bezierRotationStepper.adaptCurveIfNeeded = true;
         byte segments = 3;
         Rotation previous = controller.getPreviousRotation();
         if (!previous.equalsRotation(this.lastBezierRotation) || this.rotationKinematicState == null || this.bezierCurve == null) {
            this.rotationKinematicState = this.createKinematicState(previous, controller.getLastTickRotation());
            this.bezierCurve = BezierCurve2D.createBezierCurve(
                           previous.yaw, previous.pitch, first.yaw, first.pitch, segments, 0.3, 10.0, false);
            this.bezierTickCounter = 0;
         }
         if (this.bezierTickCounter % segments == 0) {
            this.bezierCurve = BezierCurve2D.createBezierCurve(
                           previous.yaw, previous.pitch, first.yaw, first.pitch, segments, 0.3, 10.0, false);
         }
         this.rotationKinematicState = this.bezierRotationStepper.step(this.rotationKinematicState, this.bezierCurve, 1.0F);
         Rotation stepped = new Rotation(
            (float) Mth.wrapDegrees(this.rotationKinematicState.getYaw()),
            (float) Mth.clamp(this.rotationKinematicState.getPitch(), -90.0F, 90.0F));
         rotation = RotationUtil.applyGcdFix(
            RotationUtil.updateAngle(previous.yaw, stepped.yaw, 180.0F),
            RotationUtil.updateAngle(previous.pitch, stepped.pitch, 180.0F),
            previous);
         this.lastBezierRotation = new Rotation(rotation);
         this.bezierTickCounter++;
      } else {
         float yawSpeed = this.rollActiveYawSpeed();
         float pitchSpeed = this.rollActivePitchSpeed();
         Rotation previous = controller.getPreviousRotation();
         float lastYawSpeed = RotationUtil.lastTickYawSpeed(previous, controller.getLastTickRotation());
         float steppedYaw = RotationUtil.stepYawAccelerated(yawSpeed, previous.yaw, first.yaw,
            this.getActiveYawAcceleration(), lastYawSpeed);
         float gcdPitch = RotationUtil.applyPitchGcd(first.pitch, previous.pitch);
         float lastPitchSpeed = Math.abs(previous.pitch - controller.getLastTickRotation().pitch);
         rotation = new Rotation(steppedYaw,
            RotationUtil.stepPitchAccelerated(pitchSpeed, previous.pitch, gcdPitch, this.getActivePitchAcceleration(), lastPitchSpeed));
      }

      if ((Boolean) target.getSecond()) {
         this.applyScaffoldRotation(rotation.yaw, rotation.pitch, null, false);
         return;
      }

      float yaw = rotation.yaw;
      float pitch = rotation.pitch;
      if (this.targetBlockPos == null || this.isStationaryTowering() || this.fastBridge.getValue()) {
         this.applyScaffoldRotation(yaw, pitch, null);
         return;
      }

      // recycleRotation: reuse a raycast hit when it already points at the target
      if (this.recycleRotation.getValue()) {
         HitResult hit = RayCastUtil.rayCast((float) this.mc.player.blockInteractionRange(), yaw, pitch);
         boolean towerSideFlag = !this.intave.getValue() && this.towerWhileMoving.getValue()
            && hit instanceof BlockHitResult blockHit && !blockHit.getBlockPos().equals(BlockPos.ZERO)
            && !this.mc.player.onGround()
            && this.mc.player.getY() - blockHit.getBlockPos().getY() > 2.0
            && this.mc.player.getY() - blockHit.getBlockPos().getY() < 2.5;
         if (hit instanceof BlockHitResult blockHit
            && hit.getType() == HitResult.Type.BLOCK
            && BlockUtil.isSolidBlock(blockHit.getBlockPos())
            && blockHit.getDirection() != Direction.DOWN
            && (towerSideFlag ? blockHit.getDirection() == Direction.UP : blockHit.getDirection() != Direction.UP)
            && this.targetBlockPos.equals(blockHit.getBlockPos())) {
            this.applyScaffoldRotation(yaw, pitch, blockHit);
            return;
         }
      }

      if (this.isAtBlockEdgeForYaw(yaw) && this.targetBlockPos != null) {
         float preRandomYaw = yaw;
         if (this.randomizeYaw.getValue() && this.randomizeYawChanceWhilePitchRotation.getValue() > 0.0
            && yaw == controller.getPreviousRotation().yaw) {
            this.yawRandomizationTriggered = true;
            yaw = RotationUtil.applyYawGcd((float) this.computeYawRandomOffset(true) + yaw, controller.getPreviousRotation().yaw);
         }

         ArrayList<net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult> candidates = new ArrayList<>();
         float lastPitch = 0.0F;
         float pitchLimit = !this.intave.getValue() && !this.otherRotation.getValue() ? 90.0F : 85.0F;
         float reach = (float) this.mc.player.blockInteractionRange();
         for (float candidate = 15.0F; candidate < pitchLimit; candidate += 0.04F) {
            float gcdPitch = RotationUtil.applyPitchGcd(candidate, controller.getPreviousRotation().pitch);
            if (gcdPitch != lastPitch) {
               HitResult hit = RayCastUtil.rayCast((float) reach, yaw, gcdPitch);
               if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                  boolean towerSideFlag = !this.intave.getValue() && this.towerWhileMoving.getValue()
                     && !this.mc.player.onGround()
                     && this.mc.player.getY() - blockHit.getBlockPos().getY() > 2.0
                     && this.mc.player.getY() - blockHit.getBlockPos().getY() < 2.5;
                  double hitY = blockHit.getLocation().y % 1.0;
                  if (BlockUtil.isSolidBlock(blockHit.getBlockPos())
                     && blockHit.getDirection() != Direction.DOWN
                     && (towerSideFlag ? blockHit.getDirection() == Direction.UP : blockHit.getDirection() != Direction.UP)
                     && this.targetBlockPos.equals(blockHit.getBlockPos())
                     && (hitY < 0.88 && hitY > 0.18 || !this.intave.getValue())) {
                     candidates.add(new net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult(blockHit, gcdPitch));
                  }
               }
               lastPitch = gcdPitch;
            }
         }

         net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult best =
            this.selectBestPitchCandidate(candidates, yaw);
         if (best != null) {
            net.augustusnextgen.utils.TuplePair clamped = this.clampPitchCorrection(best, yaw);
            this.applyScaffoldRotation(yaw, (Float) clamped.getFirst(), (BlockHitResult) clamped.getSecond(), true);
            return;
         }

         // extraBlockSearch: sweep the yaw around the target for any side hit
         if (this.extraBlockSearch.getValue()
            && (!this.extraBlockSearchOnlyAtClutch.getValue() || this.isBlockClutching())
            && this.mc.level.getCollisions(this.mc.player,
               this.mc.player.getBoundingBox().move(0.0, -0.5, 0.0).inflate(-0.001, 0.0, -0.001)).iterator().hasNext() == false
            && this.mc.player.onGround()) {
            int spread = (int) Math.min(30, this.yawSpeed.getMaxValue());
            BlockPos predictedPos = BlockPos.containing(
               this.mc.player.getX() + this.mc.player.getDeltaMovement().x,
               this.mc.player.getY() - 0.5,
               this.mc.player.getZ() + this.mc.player.getDeltaMovement().z);
            int count = spread * 2;
            ArrayList<Float> yaws = new ArrayList<>();
            int direction = 0;
            int step = 0;
            float high = controller.getPreviousRotation().yaw + spread;
            float low = controller.getPreviousRotation().yaw - spread;
            while (count > 0) {
               if (direction == 0) {
                  step++;
                  float up = yaw + step;
                  float down = yaw - step;
                  if (up > high) {
                     direction = 1;
                  }
                  if (down < low) {
                     direction = -1;
                  }
                  yaws.add(up);
                  yaws.add(down);
                  count -= 2;
               } else if (direction > 0) {
                  step++;
                  count--;
                  yaws.add(yaw - step);
               } else {
                  step++;
                  count--;
                  yaws.add(yaw + step);
               }
            }

            for (Float searchYaw : yaws) {
               candidates.clear();
               lastPitch = 0.0F;
               float gcdYaw = RotationUtil.applyYawGcd(searchYaw, controller.getPreviousRotation().yaw);
               for (float candidate = 15.0F; candidate < pitchLimit; candidate += 0.04F) {
                  float gcdPitch = RotationUtil.applyPitchGcd(candidate, controller.getPreviousRotation().pitch);
                  if (gcdPitch != lastPitch) {
                     HitResult hit = RayCastUtil.rayCast((float) reach, gcdYaw, gcdPitch);
                     if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                        double hitY = blockHit.getLocation().y % 1.0;
                        BlockPos offsetPos = blockHit.getBlockPos().relative(blockHit.getDirection());
                        if (BlockUtil.isSolidBlock(blockHit.getBlockPos())
                           && blockHit.getDirection() != Direction.DOWN
                           && blockHit.getDirection() != Direction.UP
                           && (offsetPos.getX() == predictedPos.getX() && offsetPos.getZ() == predictedPos.getZ() && !this.sameYBlockJumpActive
                              || this.targetBlockPos.equals(blockHit.getBlockPos()))
                           && (hitY < 0.88 && hitY > 0.18 || !this.intave.getValue())) {
                           candidates.add(new net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult(blockHit, gcdPitch));
                        }
                     }
                     lastPitch = gcdPitch;
                  }
               }
               net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult extra =
                  this.selectBestPitchCandidate(candidates, gcdYaw);
               if (extra != null) {
                  net.augustusnextgen.utils.TuplePair clamped = this.clampPitchCorrection(extra, gcdYaw);
                  this.applyScaffoldRotation(gcdYaw, (Float) clamped.getFirst(), (BlockHitResult) clamped.getSecond(), true);
                  return;
               }
            }
         }

         yaw = preRandomYaw;
      }

      this.applyScaffoldRotation(yaw, pitch, null);
   }

   private net.augustusnextgen.utils.TuplePair clampPitchCorrection(
      net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult result, float yaw) {
      RotationController controller = ClientManagers.rotationController;
      if (this.maxPitchCorrection.getValue() == 180.0) {
         return new net.augustusnextgen.utils.TuplePair(result.pitch, result.hitResult);
      }
      BlockHitResult hitResult = result.hitResult;
      float max = (float) (this.isBlockClutching() ? this.maxPitchCorrectionAtBlockClutch.getValue() : this.maxPitchCorrection.getValue());
      float clamped = Mth.clamp(result.pitch,
         controller.getPreviousRotation().pitch - max,
         controller.getPreviousRotation().pitch + max);
      if (clamped != result.pitch) {
         clamped = RotationUtil.applyPitchGcd(clamped, controller.getPreviousRotation().pitch);
         hitResult = RayCastUtil.rayCastBlocks(yaw, clamped, this.mc.player.blockInteractionRange());
      }
      return new net.augustusnextgen.utils.TuplePair(clamped, hitResult);
   }

   private net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult selectBestPitchCandidate(
      ArrayList<net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult> list, float yaw) {
      if (list == null || list.isEmpty()) {
         return null;
      }
      RotationController controller = ClientManagers.rotationController;
      switch (this.pitchSelection.getSelectedValue()) {
         case "Nearest" -> {
            list.sort(Comparator.comparingDouble(r -> Math.abs(r.pitch - controller.getPreviousRotation().pitch)));
            return list.get(0);
         }
         case "Furthest" -> {
            list.sort(Comparator.comparingDouble(r -> 180.0 - Math.abs(r.pitch - controller.getPreviousRotation().pitch)));
            return list.get(0);
         }
         case "Highest" -> {
            net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult best = null;
            for (net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult r : list) {
               if (best == null || r.pitch > best.pitch) {
                  best = r;
               }
            }
            return best;
         }
         case "Lowest" -> {
            net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult best = null;
            for (net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult r : list) {
               if (best == null || r.pitch < best.pitch) {
                  best = r;
               }
            }
            return best;
         }
         case "Mid" -> {
            final float baseYaw = yaw;
            list.sort(Comparator.comparingDouble(r -> this.getHitCenterOffset(r, baseYaw)));
            return list.get(0);
         }
         case "Random" -> {
            return list.get(DefaultRandomGenerator.instance.nextInt(0, list.size() - 1));
         }
         default -> {
            return null;
         }
      }
   }

   private double getHitCenterOffset(net.augustusnextgen.modules.world.scaffold.ScaffoldRaycastResult result, float yaw) {
      if (result.hitResult == null || result.hitResult.getLocation() == null) {
         return 0.0;
      }
      Vec3 location = result.hitResult.getLocation();
      double cx = result.hitResult.getBlockPos().getX() + 0.5;
      double cz = result.hitResult.getBlockPos().getZ() + 0.5;
      return Math.hypot(location.x - cx, location.z - cz);
   }

   /** Reference createKinematicState/captureCurrentKinematicState from reported yaw deltas. */
   private RotationKinematicState createKinematicState(Rotation previous, Rotation lastTick) {
      double yawSpeed = RotationUtil.shortestSignedAngleDelta(lastTick.yaw, previous.yaw) / 0.15 / 3.0;
      double pitchSpeed = (previous.pitch - lastTick.pitch) / 0.15 / 3.0;
      return new RotationKinematicState(
         new net.augustusnextgen.utils.math.Vec2d(yawSpeed, pitchSpeed), previous.yaw, previous.pitch);
   }

   // ------------------------------------------------------------------
   // Expand rotation (reference updateExpandRotation)
   // ------------------------------------------------------------------

   private void updateExpandRotation() {
      RotationController controller = ClientManagers.rotationController;
      float yawSpeed = this.rollActiveYawSpeed();
      float pitchSpeed = this.rollActivePitchSpeed();
      Rotation previous = controller.getPreviousRotation();
      float steppedYaw = RotationUtil.stepYawWithGcd(yawSpeed, previous.yaw,
         controller.getRealRotation().yaw);
      if (this.isStationaryTowering() && this.targetBlockPos != null) {
         Vec3 eyes = this.mc.player.getEyePosition();
         net.minecraft.world.phys.shapes.VoxelShape shape =
            this.mc.level.getBlockState(this.targetBlockPos).getShape(this.mc.level, this.targetBlockPos);
         double minX = this.targetBlockPos.getX() + shape.min(net.minecraft.core.Direction.Axis.X);
         double maxX = this.targetBlockPos.getX() + shape.max(net.minecraft.core.Direction.Axis.X);
         double minY = this.targetBlockPos.getY() + shape.min(net.minecraft.core.Direction.Axis.Y);
         double maxY = this.targetBlockPos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
         double minZ = this.targetBlockPos.getZ() + shape.min(net.minecraft.core.Direction.Axis.Z);
         double maxZ = this.targetBlockPos.getZ() + shape.max(net.minecraft.core.Direction.Axis.Z);
         Rotation toTarget = RotationUtil.getRotationsToPos(
            Mth.clamp(eyes.x, minX, maxX),
            Mth.clamp(eyes.y, minY, maxY - 0.02),
            Mth.clamp(eyes.z, minZ, maxZ),
            previous, yawSpeed, pitchSpeed, true);
         BlockPos playerColumn = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 1.0, this.mc.player.getZ());
         if (playerColumn.getX() == this.targetBlockPos.getX() && playerColumn.getZ() == this.targetBlockPos.getZ()) {
            toTarget.yaw = steppedYaw;
         }
         toTarget = RotationUtil.applyGcdFix(toTarget, previous);
         this.requestRotation(toTarget);
         return;
      }

      double length = this.expandLength.getValue();
      double horizontalSpeed = Math.hypot(this.mc.player.getDeltaMovement().x, this.mc.player.getDeltaMovement().z);
      if (horizontalSpeed > 1.0E-6) {
         length /= horizontalSpeed;
      }
      if (this.mc.player.onGround()) {
         this.expandAirYOffset = 0.0;
      }

      if (!this.mc.player.onGround() && (!this.sameY.getValue() || isRightButtonDown())) {
         this.expandAirYOffset = 1.0;
         if (PlayerUtil.predictPlayerPosition(0, this.mc.player)[9] == 1.0) {
            return;
         }
         double landX = 0.0;
         double landZ = 0.0;
         for (int i = 0; i < 10; i++) {
            double[] state = PlayerUtil.predictPlayerPosition(i, this.mc.player);
            double aboveGround = state[1] - this.lastGroundY();
            if (aboveGround > 1.0 && aboveGround < 2.0) {
               landX = state[0];
               landZ = state[2];
            }
         }
         BlockPos landPos = BlockPos.containing(landX, this.lastGroundY() - 0.1, landZ);
         if (landX != 0.0 && landZ != 0.0 && BlockUtil.isFullBlock(landPos) && !BlockUtil.isFullBlock(landPos.above())) {
            this.blockPlacementData = new BlockPlacementData(landPos, Direction.UP,
               new Vec3(landX, this.lastGroundY(), landZ));
            Rotation toPlacement = RotationUtil.getRotationsToPos(landX, this.lastGroundY(), landZ, previous, yawSpeed, pitchSpeed, false);
            float yaw = RotationUtil.stepYawWithGcd(yawSpeed, previous.yaw, toPlacement.yaw);
            float pitch = RotationUtil.updatePitchWithIntaveSin(pitchSpeed, previous.pitch, toPlacement.pitch);
            this.requestRotation(new Rotation(yaw, pitch));
            return;
         }
      }

      for (float scale = 0.5F; scale < Math.min(20.0, length); scale += 0.25F) {
         double x = this.mc.player.getX() + Mth.clamp(this.mc.player.getDeltaMovement().x * scale, -scale, scale);
         double y = this.lastGroundY() - 0.5 + this.expandAirYOffset;
         double z = this.mc.player.getZ() + Mth.clamp(this.mc.player.getDeltaMovement().z * scale, -scale, scale);
         // reference: raytrace from the expanded point back toward the player
         // at the same height (posX, d9, posZ)
         BlockHitResult hit = this.mc.level.clip(new net.minecraft.world.level.ClipContext(
            new Vec3(x, y, z), new Vec3(this.mc.player.getX(), y, this.mc.player.getZ()),
            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.mc.player));
         if (net.augustusnextgen.utils.MoveUtil.isMoving() && hit != null && hit.getType() == HitResult.Type.BLOCK
            && !hit.getBlockPos().equals(BlockPos.containing(x, y, z))) {
            this.blockPlacementData = new BlockPlacementData(hit.getBlockPos(), hit.getDirection(), hit.getLocation());
            this.targetBlockPos = this.blockPlacementData.getBlockPos();
            Rotation toPlacement = RotationUtil.getRotationsToPos(
               hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, previous, yawSpeed, pitchSpeed, false);
            float yaw = RotationUtil.stepYawWithGcd(yawSpeed, previous.yaw, toPlacement.yaw);
            float pitch = RotationUtil.updatePitchWithIntaveSin(pitchSpeed, previous.pitch, toPlacement.pitch);
            this.requestRotation(new Rotation(yaw, pitch));
            return;
         }
      }

      double x = this.mc.player.getX() + Mth.clamp(this.mc.player.getDeltaMovement().x * length, -length, length);
      double y = this.lastGroundY() - 0.5;
      double z = this.mc.player.getZ() + Mth.clamp(this.mc.player.getDeltaMovement().z * length, -length, length);
      BlockHitResult hit = this.mc.level.clip(new net.minecraft.world.level.ClipContext(
         new Vec3(x, y, z), new Vec3(this.mc.player.getX(), y, this.mc.player.getZ()),
         net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.mc.player));
      if (net.augustusnextgen.utils.MoveUtil.isMoving() && hit != null && hit.getType() == HitResult.Type.BLOCK) {
         this.blockPlacementData = new BlockPlacementData(hit.getBlockPos(), hit.getDirection(), hit.getLocation());
         this.targetBlockPos = this.blockPlacementData.getBlockPos();
         Rotation toPlacement = RotationUtil.getRotationsToPos(
            hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, previous, yawSpeed, pitchSpeed, false);
         float yaw = RotationUtil.stepYawWithGcd(yawSpeed, previous.yaw, toPlacement.yaw);
         float pitch = RotationUtil.updatePitchWithIntaveSin(pitchSpeed, previous.pitch, toPlacement.pitch);
         this.requestRotation(new Rotation(yaw, pitch));
      } else {
         this.requestRotation(controller.getPreviousRotation());
      }
   }

   private boolean isRightButtonDown() {
      return this.mc.mouseHandler.isRightPressed();
   }

   private double lastGroundY() {
      // reference mc.thePlayer.lastGroundY: tracked while onGround each tick
      if (this.mc.player.onGround()) {
         return this.mc.player.getY();
      }
      return this.lastGroundYField;
   }

   private void requestRotation(Rotation rotation) {
      MoveFixMode moveFixMode = switch (this.moveFix.getSelectedValue()) {
         case "Default" -> MoveFixMode.DEFAULT;
         case "Advanced" -> MoveFixMode.ADVANCED;
         default -> MoveFixMode.NONE;
      };
      ClientManagers.rotationController.requestRotation(rotation, -1, this,
         moveFixMode, this.moveFixIntave.getValue() && !this.moveFix.getSelectedValue().equals("None"));
   }

   // ------------------------------------------------------------------
   // Block search (reference findBlockPlacementData)
   // ------------------------------------------------------------------

   private BlockPlacementData findBlockPlacementData() {
      RotationController controller = ClientManagers.rotationController;
      if (Math.abs(this.mc.player.getDeltaMovement().z) < 1.0E-6 && Math.abs(this.mc.player.getDeltaMovement().x) < 1.0E-6) {
         for (int i = 1; i < 4; i++) {
            BlockPos pos = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - i, this.mc.player.getZ());
            if (BlockUtil.isSolidBlock(pos)) {
               return new BlockPlacementData(pos, Direction.UP,
                  new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
            }
         }
      }

      boolean lookForward;
      if (this.isTellyBridgeEnabled()) {
         lookForward = !this.shouldRotateBackwardInTelly();
      } else if (!this.flickMode.getSelectedValue().equals("None")) {
         lookForward = this.targetBlockPos == null || !this.isAtBlockEdge();
      } else {
         lookForward = false;
      }
      float flickOffset = lookForward ? -180.0F : 0.0F;

      float realYaw = controller.getRealRotation().yaw;
      Vec3 look = RotationUtil.getVectorForRotation(controller.getRealRotation().pitch, realYaw - 180.0F + flickOffset);
      double dx = (this.mc.player.xOld - this.mc.player.getX() == 0.0 ? look.x : this.mc.player.xOld - this.mc.player.getX()) * 2.0;
      double dz = (this.mc.player.zOld - this.mc.player.getZ() == 0.0 ? look.z : this.mc.player.zOld - this.mc.player.getZ()) * 2.0;

      ArrayList<BlockPlacementData> candidates = new ArrayList<>();
      ArrayList<BlockPos> seen = new ArrayList<>();
      float yOffset = this.sameY.getValue() && !this.rightClickHeldOnGround ? (float) (this.mc.player.getY() - this.lastGroundY()) : 0.0F;
      float reach = this.sameY.getValue() && !this.rightClickHeldOnGround ? 4.5F : 1.0F;
      double[] depths = new double[]{1.5, 0.5, 2.5, 3.5};

      for (double depth : depths) {
         double x = this.mc.player.getX() + dx;
         double y = this.mc.player.getY() - (depth + yOffset);
         double z = this.mc.player.getZ() + dz;
         double vx = x - this.mc.player.getX();
         double vz = z - this.mc.player.getZ();
         float targetYaw = (float) (Math.atan2(vz, vx) * 180.0 / Math.PI - 90.0);
         // reference: the fan rays run horizontally (pitch target 0) from the
         // depth-offset origin below the feet
         float targetPitch = 0.0F;
         float steppedYaw = RotationUtil.updateAngle(controller.getPreviousRotation().yaw, targetYaw, 180.0F);
         float steppedPitch = RotationUtil.updateAngle(controller.getPreviousRotation().pitch, targetPitch, 180.0F);

         for (float sweep = -45.0F; sweep <= 45.0F; sweep++) {
            Vec3 dir = RotationUtil.getVectorForRotation(steppedPitch, steppedYaw + sweep);
            Vec3 from = new Vec3(x, y, z);
            BlockHitResult hit = this.mc.level.clip(new net.minecraft.world.level.ClipContext(
               from, from.add(dir.scale(reach)),
               net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.mc.player));
            if (hit.getType() == HitResult.Type.BLOCK
               && BlockUtil.isSolidBlock(hit.getBlockPos())
               && !seen.contains(hit.getBlockPos())
               && (!BlockUtil.isWalkableBlock(hit.getBlockPos().above()) || this.sameYBlockJumpActive)) {
               BlockPos pos = hit.getBlockPos();
               double score = Math.sqrt(this.mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))
                  + (depth == 1.5 && this.sameYBlock.getValue() ? -10 : 0)
                  + sweep / 20.0
                  - (pos.equals(this.lastPlacedBlockPos) ? 1.5 : 0.0);
               candidates.add(new BlockPlacementData(pos, hit.getDirection(), hit.getLocation(), score));
               seen.add(pos);
            }
         }
      }

      candidates.sort(Comparator.comparingDouble(BlockPlacementData::getScore));
      if (!candidates.isEmpty()) {
         return candidates.get(0);
      }

      // fallback: full 360 sweep
      for (double depth : depths) {
         double x = this.mc.player.getX() + dx;
         double y = this.mc.player.getY() - (depth + yOffset);
         double z = this.mc.player.getZ() + dz;
         float targetYaw = (float) (Math.atan2(z - this.mc.player.getZ(), x - this.mc.player.getX()) * 180.0 / Math.PI - 90.0);
         float steppedYaw = RotationUtil.updateAngle(controller.getPreviousRotation().yaw, targetYaw, 180.0F);

         float steppedPitch = RotationUtil.updateAngle(controller.getPreviousRotation().pitch, 0.0F, 180.0F);
         for (float sweep = 0.0F; sweep <= 360.0F; sweep++) {
            Vec3 dir = RotationUtil.getVectorForRotation(steppedPitch, steppedYaw + sweep);
            Vec3 from = new Vec3(x, y, z);
            BlockHitResult hit = this.mc.level.clip(new net.minecraft.world.level.ClipContext(
               from, from.add(dir.scale(4.5)),
               net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.mc.player));
            if (hit.getType() == HitResult.Type.BLOCK
               && BlockUtil.isSolidBlock(hit.getBlockPos())
               && !seen.contains(hit.getBlockPos())
               && (!BlockUtil.isWalkableBlock(hit.getBlockPos().above()) || this.sameYBlockJumpActive)) {
               BlockPos pos = hit.getBlockPos();
               double score = Math.sqrt(this.mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))
                  + (depth == 1.5 && this.sameYBlock.getValue() ? -10 : 0);
               candidates.add(new BlockPlacementData(pos, hit.getDirection(), hit.getLocation(), score));
               seen.add(pos);
            }
         }
      }

      candidates.sort(Comparator.comparingDouble(BlockPlacementData::getScore));
      if (!candidates.isEmpty()) {
         return candidates.get(0);
      }

      for (int i = 1; i < 4; i++) {
         BlockPos pos = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - i, this.mc.player.getZ());
         if (BlockUtil.isSolidBlock(pos)) {
            return new BlockPlacementData(pos, Direction.UP,
               new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
         }
      }
      return null;
   }

   // ------------------------------------------------------------------
   // Placement (reference onClick + placeTopBlock/placeSideBlock)
   // ------------------------------------------------------------------

   private void applyScaffoldRotation(float yaw, float pitch, BlockHitResult hit) {
      this.applyScaffoldRotation(yaw, pitch, hit, false);
   }

   private void applyScaffoldRotation(float yaw, float pitch, BlockHitResult hit, boolean pitchSearch) {
      RotationController controller = ClientManagers.rotationController;
      this.overrideRayTrace = hit;
      if (this.randomizeYaw.getValue() && this.randomizeYawChanceWhilePitchRotation.getValue() > 0.0
         && pitch != controller.getPreviousRotation().pitch && !pitchSearch
         && yaw == controller.getPreviousRotation().yaw) {
         this.yawRandomizationTriggered = true;
         yaw = RotationUtil.applyYawGcd((float) this.computeYawRandomOffset(true) + yaw, controller.getPreviousRotation().yaw);
         if (this.overrideRayTrace != null) {
            this.overrideRayTrace = RayCastUtil.rayCastBlocks(yaw, pitch, this.mc.player.blockInteractionRange());
         }
      }

      if (yaw != controller.getPreviousRotation().yaw || this.getPitchRandomizeChance() > 0.0
         && this.randomizePitch.getValue() && pitch == controller.getPreviousRotation().pitch) {
         this.pitchRandomizationTriggered = true;
         pitch = RotationUtil.applyPitchGcd(
            (float) this.computePitchRandomOffset(yaw != controller.getPreviousRotation().yaw) + pitch,
            controller.getPreviousRotation().pitch);
         if (this.overrideRayTrace != null) {
            this.overrideRayTrace = RayCastUtil.rayCastBlocks(yaw, pitch, this.mc.player.blockInteractionRange());
         }
      }

      if (this.fastBridge.getValue() && (yaw != controller.getPreviousRotation().yaw
         || pitch != controller.getPreviousRotation().pitch)) {
         this.resetFastBridgeState();
      }

      this.requestRotation(new Rotation(yaw, pitch));
   }

   private double computeYawRandomOffset(boolean whilePitchRotation) {
      double chance = whilePitchRotation ? this.randomizeYawChanceWhilePitchRotation.getValue() : this.getYawRandomizeChance();
      if (Math.random() * 100.0 > chance) {
         return 0.0F;
      }
      float offset;
      if (this.otherYawRandomization.getValue()) {
         double time = this.mc.player.tickCount * 0.75;
         offset = (float) Math.sin(time + DefaultRandomGenerator.instance.nextFloat(-0.2F, 0.2F)) * 0.75F;
      } else {
         offset = DefaultRandomGenerator.instance.nextFloat(
            (float) -this.randomizeYawVal.getLastValue(), (float) this.randomizeYawVal.nextValue());
      }
      if (this.yawRandomizeCounter.hasReached(this.randomizeYawInterval.getLastIntValue())) {
         this.yawRandomizeCounter.reset();
         this.randomizeYawInterval.nextValue();
         this.randomizeYawVal.nextValue();
         this.yawRandomizationTriggered = false;
      }
      return offset;
   }

   public double computePitchRandomOffset(boolean whileYawRotation) {
      double chance = whileYawRotation ? this.randomizePitchChanceWhileYawRotation.getValue() : this.getPitchRandomizeChance();
      if (Math.random() * 100.0 > chance) {
         return 0.0F;
      }
      float offset;
      if (this.otherPitchRandomization.getValue()) {
         double time = this.mc.player.tickCount * 0.75;
         offset = (float) Math.sin(time + DefaultRandomGenerator.instance.nextFloat(-0.2F, 0.2F) + 1000.0) * 0.75F;
      } else {
         offset = DefaultRandomGenerator.instance.nextFloat(
            (float) -this.randomizePitchVal.getLastValue(), (float) this.randomizePitchVal.nextValue());
      }
      if (this.pitchRandomizeCounter.hasReached(this.randomizePitchInterval.getLastIntValue())) {
         this.pitchRandomizeCounter.reset();
         this.randomizePitchInterval.nextValue();
         this.randomizePitchVal.nextValue();
         this.pitchRandomizationTriggered = false;
      }
      return offset;
   }

   private double getYawRandomizeChance() {
      BlockPos below = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ());
      return BlockUtil.isAirBlock(below) ? this.randomizeYawChanceOnAir.getValue() : this.randomizeYawChanceOnBlock.getValue();
   }

   private double getPitchRandomizeChance() {
      BlockPos below = BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ());
      return BlockUtil.isAirBlock(below) ? this.randomizePitchChanceInAir.getValue() : this.randomizePitchChanceOnBlock.getValue();
   }

   private boolean canClickWithPause() {
      return !this.clickPause.getValue() || this.bridgeClickController.shouldClickAtEdge();
   }

   private boolean wouldFallNextTick() {
      return this.mc.player.onGround() && this.forcePlaceIfYouWouldFallDown.getValue()
         && PlayerUtil.predictPlayerPosition(0, this.mc.player)[9] != 1.0;
   }

   /** The click gating + placement — runs after the rotation packet was sent. */
   @Override
   public void onRotationApplied() {
      if (this.mc.player == null || this.mc.level == null || !this.isToggled() || this.waitingForStartEdge) {
         return;
      }
      if (!ClientManagers.rotationController.isOwnedBy(this)) {
         return;
      }
      if (!this.canRunScaffoldInCurrentScreen()) {
         return;
      }

      // reference onClick gating (lines 1306-1341)
      RotationController controller = ClientManagers.rotationController;
      this.intaveBlockPlacePenalty = 0.0;
      double yawDelta = Math.abs(controller.getCurrentRotation().yaw - controller.getPreviousRotation().yaw);
      double pitchDelta = Math.abs(controller.getCurrentRotation().pitch - controller.getPreviousRotation().pitch);
      boolean rotatingFast = pitchDelta > 2.0 || yawDelta > 2.0;
      if (rotatingFast) {
         this.startAtEdgeDelayCounter.reset();
      }

      boolean allowPlace;
      if (!rotatingFast && !this.startAtEdgeDelayCounter.hasReached(this.startAtEdgeDelay.getLastIntValue())) {
         allowPlace = this.startAtEdge.getValue() && !this.hasPlacedFirstBlock
            && (!this.checkBlockClutchState(true) || !this.ignoreStartAtEdgeAtBlockClutch.getValue());
         // matches the reference: gate still applies in this state
      } else {
         allowPlace = true;
      }

      if (this.isBlockClutching()) {
         if (yawDelta > this.maxYawRotationDeltaToPlaceBlocksAtBlockClutch.getValue()
            || pitchDelta > this.maxPitchRotationDeltaToPlaceBlocksAtBlockClutch.getValue()) {
            allowPlace = false;
         }
      } else if (yawDelta > this.maxYawRotationDeltaToPlaceBlocks.getValue()
         || pitchDelta > this.maxPitchRotationDeltaToPlaceBlocks.getValue()) {
         allowPlace = false;
      }

      if (this.stopClickingAtSneaking.getValue() && this.sneakingOnGroundForEdge && this.placedBlockSinceEnable) {
         allowPlace = false;
      }

      if (this.strictYaw.getValue() && this.directionChangePending
         && (!this.ignoreStartDelayAfterDirectionChangeAtBlockClutch.getValue() || !this.isBlockClutching())
         && this.hasPlacedFirstBlock) {
         if (rotatingFast) {
            this.directionChangeDelayCounter.reset();
         }
         if (!this.directionChangeDelayCounter.hasReached(this.startDelayAfterDirectionChange.getLastIntValue())) {
            allowPlace = false;
            this.ticksSinceDirectionChange = 0;
         } else {
            this.postDirectionChangeSneakTicks = DefaultRandomGenerator.instance.nextInt(1, 3);
            this.startDelayAfterDirectionChange.nextValue();
            this.directionChangePending = false;
         }
      }

      if (!allowPlace || this.targetBlockPos == null) {
         return;
      }
      if (!(BlockUtil.isValidScaffoldBlock(this.mc.player.getMainHandItem())
         || this.silentMode.getSelectedValue().equals("Exploit"))) {
         return;
      }

      // Expand path: place from the placement data directly (reference 1362-1420)
      if (this.expand.getValue() && !this.isStationaryTowering() && this.blockPlacementData != null) {
         BlockHitResult hit = new BlockHitResult(this.blockPlacementData.getHitVec(),
            this.blockPlacementData.getFacing(), this.blockPlacementData.getBlockPos(), false);
         if (this.clickPause.getValue() && !this.bridgeClickController.shouldClickAtEdge()) {
            return;
         }
         this.bridgeClickController.handleBlockClick(hit, () -> this.placeBlock(hit));
         return;
      }

      // Standard path: raytrace at the CURRENT (silent) rotation — this is
      // the modern equivalent of the objectMouseOver override (reference
      // onRayCast + the objectMouseOver click path)
      BlockHitResult hit = this.overrideRayTrace != null ? this.overrideRayTrace
         : RayCastUtil.rayCastBlocks(this.mc.player.getYRot(), this.mc.player.getXRot(), this.mc.player.blockInteractionRange());
      this.overrideRayTrace = null;
      if (hit == null || hit.getType() != HitResult.Type.BLOCK
         || !BlockUtil.isSolidBlock(hit.getBlockPos())) {
         return;
      }

      boolean hoverGate = !this.hover.getValue() || this.hoverOffsetActive;
      if (hit.getDirection() == Direction.UP) {
         boolean topGating = (!this.sameY.getValue() || this.rightClickHeldOnGround || this.isStationaryTowering())
            && hit.getBlockPos().equals(this.targetBlockPos)
            && this.canClickWithPause()
            && hoverGate
            && !this.sameYBlockTopPlaced;
         if (topGating) {
            this.bridgeClickController.handleBlockClick(hit, () -> this.placeBlock(hit));
         }
      } else {
         // side placement (reference lines 1459-1494): empty collision below
         // or stationary pitch, and not in sameYBlock jump
         boolean canPlaceSide = (hit.getBlockPos().equals(this.targetBlockPos)
            || this.mc.level.getCollisions(this.mc.player,
               this.mc.player.getBoundingBox().move(0.0, -0.5, 0.0).inflate(-0.001, 0.0, -0.001)).iterator().hasNext() == false
               && this.mc.player.onGround()
               || controller.getCurrentRotation().pitch == controller.getPreviousRotation().pitch)
            && !this.sameYBlockJumpActive;
         if (canPlaceSide && this.canClickWithPause() && this.canPlaceAtEdge()) {
            this.bridgeClickController.handleBlockClick(hit, () -> this.placeBlock(hit), this.wouldFallNextTick());
         }
      }
   }

   /** Reference placeTopBlock/placeSideBlock via the modern useItemOn path. */
   private boolean placeBlock(BlockHitResult hit) {
      if (this.intaveBlockPlacePenalty != 0.0) {
         return false;
      }
      if (this.mc.player == null || this.mc.gameMode == null) {
         return false;
      }
      int savedSlot = -1;
      if (this.silentMode.getSelectedValue().equals("Exploit")) {
         int blockSlot = this.getSelectedBlockSlot();
         if (blockSlot >= 0) {
            ItemStack stack = this.mc.player.getInventory().getItem(blockSlot);
            if (!PlayerUtil.canPlaceBlockAt(stack, hit.getBlockPos(), hit.getDirection(), hit.getLocation())) {
               return false;
            }
         }
         savedSlot = this.switchToExploitSlot();
      }

      net.minecraft.world.InteractionResult result = net.minecraft.world.InteractionResult.PASS;
      try {
         result = this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hit);
      } catch (Exception e) {
         AugustusNextGen.LOGGER.debug("Scaffold useItemOn failed", e);
      }

      boolean placed = false;
      if (result == net.minecraft.world.InteractionResult.SUCCESS) {
         placed = true;
         this.hasPlacedFirstBlock = true;
         this.placedBlocksSinceSneak++;
         this.fastBridgePlacedBlocks++;
         this.blocksPlacedSinceJump++;
         this.ticksSinceFastBridgePlace = 0;
         this.lastRightClickTimer.reset();
         this.lastPlaceTimer.reset();
         this.moonWalkEdgeExpandDist = -DefaultRandomGenerator.instance.nextDouble(
            this.moonWalkStartDistToBlock.getMinValue(), this.moonWalkStartDistToBlock.getMaxValue());
         this.ticksSinceLastPlace = 0;
         this.postPlacementStrafeTicks.nextValue();
         this.placedBlockSinceEnable = true;
         this.lastPlacedBlockPos = hit.getBlockPos().relative(hit.getDirection());
         this.swingHandIfAllowed();
         if (this.sameYBlockJumpActive) {
            this.sameYBlockTopPlaced = true;
         }
      }

      this.restoreExploitSlot(savedSlot);
      return placed;
   }

   private void swingHandIfAllowed() {
      if (!this.noSwing.getValue() || !this.serverSideNoSwing.getValue()) {
         this.mc.player.swing(InteractionHand.MAIN_HAND);
      }
   }

   private int switchToExploitSlot() {
      if (!this.silentMode.getSelectedValue().equals("Exploit")) {
         return -1;
      }
      int slot = this.getSelectedBlockSlot();
      int current = this.mc.player.getInventory().getSelectedSlot();
      if (slot >= 0) {
         this.mc.player.getInventory().setSelectedSlot(slot);
      }
      return current;
   }

   private void restoreExploitSlot(int slot) {
      if (this.silentMode.getSelectedValue().equals("Exploit") && slot >= 0 && this.mc.player != null) {
         this.mc.player.getInventory().setSelectedSlot(slot);
      }
   }

   // ------------------------------------------------------------------
   // Slots (reference countHotbarBlocks/getSelectedBlockSlot/updateSelectedBlockSlot)
   // ------------------------------------------------------------------

   private int countHotbarBlocks() {
      int count = 0;
      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && BlockUtil.isValidScaffoldBlock(stack)) {
            count += stack.getCount();
         }
      }
      return count;
   }

   private int getSelectedBlockSlot() {
      return this.selectedBlockSlot;
   }

   private void updateSelectedBlockSlot() {
      int bestSize = -1;
      int bestSlot = -1;
      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && BlockUtil.isValidScaffoldBlock(stack)) {
            int threshold = this.slotMinStackThresholds.containsKey(i)
               ? this.slotMinStackThresholds.get(i)
               : this.stackCountToStartSwitchProcess.getLastIntValue();
            if (stack.getCount() > threshold) {
               if (!this.useBiggestStackSilent.getValue()) {
                  bestSlot = i;
                  break;
               }
               if (stack.getCount() > bestSize) {
                  bestSize = stack.getCount();
                  bestSlot = i;
               }
            }
         }
      }

      if (this.silentMode.getSelectedValue().equals("Exploit")) {
         this.selectedBlockSlot = bestSlot;
         this.firstSilentSwitchPending = false;
      } else if (this.selectedBlockSlot == bestSlot) {
         this.silentSwitchCounter.reset();
      } else if (bestSlot < 0) {
         this.selectedBlockSlot = bestSlot;
      } else if (this.silentSwitchCounter.hasReached(
         (this.firstSilentSwitchPending ? this.silentStartDelay.getLastIntValue() : this.silentSwitchDelay.getLastIntValue()) + 1)) {
         this.slotMinStackThresholds.put(bestSlot, this.stackCountToStartSwitchProcess.getLastIntValue());
         this.selectedBlockSlot = bestSlot;
         this.firstSilentSwitchPending = false;
         this.silentSwitchDelay.nextValue();
         this.stackCountToStartSwitchProcess.nextValue();
      }
   }

   // ------------------------------------------------------------------
   // Edge / clutch helpers (reference)
   // ------------------------------------------------------------------

   private boolean isBlockClutching() {
      return this.checkBlockClutchState(false);
   }

   private boolean checkBlockClutchState(boolean strict) {
      if (this.mc.player.onGround()) {
         return false;
      }
      if (this.mc.player.fallDistance > 3.0F) {
         return true;
      }
      if (this.mc.player.hurtTime != 0) {
         return true;
      }
      return this.mc.player.getY() < this.lastGroundY() + (strict ? 0.5 : 0.9)
         && this.mc.player.getDeltaMovement().y < 0.0;
   }

   private boolean isImproveClutchConditionMet() {
      return this.improveOnlyAtClutch.getValue() && this.improve.getValue() && this.isBlockClutching();
   }

   private boolean shouldIgnoreStaticPitchForClutch() {
      return this.ignoreStaticPitchForBlockClutches.getValue() && this.staticPitchBool.getValue() && this.isBlockClutching();
   }

   private boolean shouldIgnoreDiagonalStaticPitchForClutch() {
      return this.ignoreStaticPitchForBlockClutchesDiagonal.getValue() && this.staticPitchBoolDiagonal.getValue() && this.isBlockClutching();
   }

   private boolean isIntaveFastSneakActive() {
      float yaw = Mth.wrapDegrees(ClientManagers.rotationController.getPreviousRotation().yaw);
      return this.intave.getValue()
         && this.intaveFast.getValue()
         && net.augustusnextgen.utils.MoveUtil.isMoving()
         && !this.isStationaryTowering()
         && (yaw > -2.0F && yaw < 2.0F || yaw > 88.0F && yaw < 92.0F || yaw < -178.0F || yaw > 178.0F || yaw < -88.0F && yaw > -92.0F)
         && this.mc.player.onGround()
         && !this.mc.options.keyJump.isDown();
   }

   private boolean isEarlySneakCalculationActive() {
      if (!this.earlySneakCalculation.getValue()) {
         return false;
      }
      if (!this.earlySneakCalculationOnlyAtSpeedEffect.getValue()) {
         return true;
      }
      return this.mc.player.hasEffect(MobEffects.SPEED);
   }

   private boolean isToweringWhileMoving() {
      return !this.mc.player.onGround() && this.towerWhileMoving.getValue()
         && net.augustusnextgen.utils.MoveUtil.isMoving()
         && this.mc.player.getY() - this.lastGroundY() > 1.0;
   }

   private boolean isStationaryTowering() {
      return this.mc.options.keyJump.isDown()
         && Math.abs(this.mc.player.getDeltaMovement().z) < 0.01 && Math.abs(this.mc.player.getDeltaMovement().x) < 0.01;
   }

   public boolean isAtBlockEdge() {
      return this.isAtBlockEdgeForYaw(ClientManagers.rotationController.getPreviousRotation().yaw);
   }

   private boolean isAtBlockEdgeForYaw(float yaw) {
      if (this.isToweringWhileMoving()) {
         return true;
      }
      if (this.edgeRotateCheck.getValue() && this.targetBlockPos != null) {
         if (!this.isOutsideTargetBlockBounds()) {
            if (!this.isPredictedOutsideNextBlock(yaw)) {
               return false;
            }
         }
         return true;
      }
      return BlockUtil.isAirBlock(BlockPos.containing(this.mc.player.getX(), this.mc.player.getY() - 0.5, this.mc.player.getZ()));
   }

   public boolean isOutsideTargetBlockBounds() {
      if (this.targetBlockPos == null) {
         return false;
      }
      double high = 1.282;
      double low = 0.282;
      double x = this.mc.player.getX();
      double z = this.mc.player.getZ();
      return x > this.targetBlockPos.getX() + high || x < this.targetBlockPos.getX() - low
         || z > this.targetBlockPos.getZ() + high || z < this.targetBlockPos.getZ() - low;
   }

   public boolean isPredictedOutsideNextBlock(float yaw) {
      double[] predicted = PlayerUtil.predictPlayerPosition(0, this.mc.player);
      BlockPos pos = this.findNextRaytracedBlockPos();
      if (pos == null) {
         return false;
      }
      double highX = pos.getX() + 1.285;
      double lowX = pos.getX() - 0.285;
      double highZ = pos.getZ() + 1.285;
      double lowZ = pos.getZ() - 0.285;
      return predicted[0] > highX || predicted[0] < lowX || predicted[2] > highZ || predicted[2] < lowZ;
   }

   private BlockPos findNextRaytracedBlockPos() {
      ArrayList<Float> pitches = new ArrayList<>();
      RotationController controller = ClientManagers.rotationController;
      float pitchLimit = !this.intave.getValue() && !this.otherRotation.getValue() ? 90.0F : 85.0F;
      for (float pitch = 15.0F; pitch < pitchLimit; pitch += 0.05F) {
         BlockHitResult hit = RayCastUtil.rayCastBlocks(controller.getPreviousRotation().yaw, pitch, this.mc.player.blockInteractionRange());
         if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            if (hit.getDirection() == Direction.EAST) {
               return hit.getBlockPos().east();
            }
            if (hit.getDirection() == Direction.WEST) {
               return hit.getBlockPos().west();
            }
            if (hit.getDirection() == Direction.NORTH) {
               return hit.getBlockPos().north();
            }
            if (hit.getDirection() == Direction.SOUTH) {
               return hit.getBlockPos().south();
            }
         }
      }
      return null;
   }

   public boolean canPlaceAtEdge() {
      return this.isAtBlockEdge() && this.edgeRotateCheck.getValue() && this.edgePlaceCheck.getValue()
         || !this.edgeRotateCheck.getValue() || !this.edgePlaceCheck.getValue();
   }

   private void resetFastBridgeState() {
      this.fastBridgeResetting = false;
      this.fastBridgePlacedBlocks = 0;
      this.fastBridgeSetupTicks = 0;
      this.fastBridgeJumpCount = 0;
      this.ticksSinceFastBridgePlace = 0;
      this.fastBridgeSneakSetupTicks = 0;
      this.lastFastBridgePosX = 0.0;
      this.lastFastBridgePosZ = 0.0;
   }

   /** World-load reset hook (wired from ClientManagers). */
   public void onWorldLoad() {
      PlayerInputBridge.reset();
      SafeWalkBridge.reset();
      ClickControl.reset();
      this.targetBlockPos = null;
      this.blockPlacementData = null;
      this.hasPlacedFirstBlock = false;
      this.placedBlockSinceEnable = false;
      this.intave14TimeBlockPlaceCheck.reset();
   }
}
