package net.galaxihd.create_frapple.infrastructure.config;

import com.zurrtum.create.catnip.config.ConfigBase;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigBool;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigEnum;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigFloat;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigGroup;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigInt;

public class CServer extends ConfigBase {
   public final ConfigGroup ammo = this.group(1, "ammo", new String[]{"What a shot costs"});
   public final ConfigEnum<CServer.AmmoMode> ammoMode = this.e(
      CServer.AmmoMode.SLIME,
      "ammoMode",
      new String[]{
         "SLIME: each stick spends a charge. DURABILITY: it wears out instead. BACKTANK: air from a worn Backtank, wearing out when the air runs dry. FREE: neither"
      }
   );
   public final ConfigInt chargesPerBall = this.i(5, 1, 1000, "chargesPerBall", new String[]{"Charges from one slime ball"});
   public final ConfigInt chargesPerLevel = this.i(5, 0, 1000, "chargesPerLevel", new String[]{"Extra charges per Capacity level"});
   public final ConfigInt shotsPerTank = this.i(
      150, 1, 100000, "shotsPerTank", new String[]{"BACKTANK: sticks from one Backtank's air, before the Backtank's own Capacity"}
   );
   public final ConfigBool backtankFallback = this.b(
      true, "backtankFallback", new String[]{"BACKTANK: with no air left, wear the Frapple down instead. Off means no air, no tongue"}
   );
   public final ConfigInt sticksPerWear = this.i(
      2,
      1,
      20,
      "sticksPerWear",
      new String[]{"DURABILITY: sticks per point of durability, on average (BACKTANK wears a point per stick once the air is gone, as Create's tools do)"}
   );
   public final ConfigGroup tongue = this.group(1, "tongue", new String[]{"Reach and reeling"});
   public final ConfigInt reach = this.i(24, 4, 128, "reach", new String[]{"How far the tongue reaches, in blocks"});
   public final ConfigFloat reachPerLevel = this.f(
      0.33F, 0.0F, 2.0F, "reachPerLevel", new String[]{"Extra reach per Extendo Tongue level, as a share of the base"}
   );
   public final ConfigFloat reelSpeed = this.f(1.0F, 0.25F, 4.0F, "reelSpeed", new String[]{"How hard and fast the tongue reels"});
   public final ConfigInt chainSway = this.i(
      200, 100, 400, "chainSway", new String[]{"How hard loops, corners and speed changes swing you out under a chain or rope, like a swing ride, in percent"}
   );
   public final ConfigBool sneakLowers = this.b(
      true, "sneakLowers", new String[]{"Holding still while sneak-swinging lowers you down the tongue (or winds you up when you're above the hook)"}
   );
   public final ConfigInt rappelSpeed = this.i(100, 0, 300, "rappelSpeed", new String[]{"How fast holding still lowers you, in percent"});
   public final ConfigInt swingPump = this.i(
      100, 0, 300, "swingPump", new String[]{"How much movement keys and the sneak-jump kick build a sneak swing, in percent"}
   );
   public final ConfigInt swingSpeed = this.i(
      130, 50, 300, "swingSpeed", new String[]{"Gravity on a sneak swing, in percent: higher swings faster. 100 matches the reel's"}
   );
   public final ConfigInt overStretch = this.i(
      30,
      0,
      100,
      "overStretch",
      new String[]{"How far past its reach sneaking can stretch the tongue, in percent; letting go of sneak flings you, and past this it snaps"}
   );
   public final ConfigInt catchKeep = this.i(95, 50, 100, "catchKeep", new String[]{"Share of your speed kept when a slack tongue snaps tight, in percent"});
   public final ConfigFloat hangLength = this.f(
      0.75F, 0.5F, 8.0F, "hangLength", new String[]{"Blocks from the tongue's tip to the top of your head when you dangle, under a ceiling or a chain"}
   );
   public final ConfigFloat reelPerLevel = this.f(0.3F, 0.0F, 2.0F, "reelPerLevel", new String[]{"Extra reel strength per Ripp-it level"});
   public final ConfigFloat leapPerLevel = this.f(0.4F, 0.0F, 2.0F, "leapPerLevel", new String[]{"Extra jump off a tongue per Leapfrog level"});
   public final ConfigGroup movement = this.group(1, "movement", new String[]{"Flight"});
   public final ConfigFloat airControl = this.f(1.0F, 0.0F, 3.0F, "airControl", new String[]{"How much you can steer in the air"});
   public final ConfigGroup rules = this.group(1, "rules", new String[]{"What is allowed"});
   public final ConfigBool dualWield = this.b(true, "dualWield", new String[]{"Two Frapples at once"});
   public final ConfigBool ropeWrapping = this.b(true, "ropeWrapping", new String[]{"The tongue wraps round corners"});
   public final ConfigBool stickToEntities = this.b(true, "stickToEntities", new String[]{"The tongue sticks to mobs, players and vehicles"});
   public final ConfigBool stickToContraptions = this.b(
      true, "stickToContraptions", new String[]{"The tongue sticks to contraptions, trains and Sable sub-levels"}
   );
   public final ConfigEnum<CServer.Mounted> whenMounted = this.e(
      CServer.Mounted.DISMOUNT,
      "whenMounted",
      new String[]{
         "Firing while riding something. DISMOUNT: hop off and get reeled. STAY: the tongue holds and you stay put until you get off. DRAG: a mob or vehicle you ride gets reeled along with you (seats still let you off)"
      }
   );
   public final ConfigBool grabPackages = this.b(true, "grabPackages", new String[]{"The tongue takes packages off chain conveyors into your inventory"});
   public final ConfigBool tongueWrenching = this.b(
      false, "tongueWrenching", new String[]{"Sneak-firing from the ground at what a Wrench can pick up or take apart brings it to your inventory"}
   );
   public final ConfigBool wrenchInOtherHand = this.b(true, "wrenchInOtherHand", new String[]{"Tongue wrenching needs a Wrench in your other hand"});
   public final ConfigBool seatLanding = this.b(true, "seatLanding", new String[]{"Reeling onto a seat sits you in it"});
   public final ConfigGroup flycatcher = this.group(1, "flycatcher", new String[]{"Dragging things to you"});
   public final ConfigBool dragPlayers = this.b(true, "dragPlayers", new String[]{"Flycatcher can drag other players, where PvP and teams allow"});
   public final ConfigBool dragTrains = this.b(true, "dragTrains", new String[]{"Flycatcher can drag trains along their track"});
   public final ConfigGroup dangerZone = this.group(
      1, "dangerZone", new String[]{"DANGER ZONE: unbalanced on purpose. Percentages, today's game is the default"}
   );
   public final ConfigInt maxSpeed = this.i(100, 50, 400, "maxSpeed", new String[]{"Top speed"});
   public final ConfigInt vaultPower = this.i(100, 0, 1000, "vaultPower", new String[]{"Strength of the jump off a tongue"});
   public final ConfigInt wallDamage = this.i(100, 0, 1000, "wallDamage", new String[]{"Damage from hitting a wall at speed, 0 is harmless"});
   public final ConfigInt bareFlycatcher = this.i(
      0, 0, 300, "bareFlycatcher", new String[]{"Pull strength with no Flycatcher enchantment, 0 means it is needed"}
   );
   public final ConfigInt bossPull = this.i(0, 0, 200, "bossPull", new String[]{"Pull strength on bosses, 0 means they stay put"});
   public final ConfigInt protectedPull = this.i(
      0, 0, 200, "protectedPull", new String[]{"Pull strength on mobs that packs or other mods protect, 0 keeps them safe"}
   );

   public CServer() {
   }

   public String getName() {
      return "server";
   }

   public CServer.AmmoMode mode() {
      return this.ammoMode.get();
   }

   public boolean usesSlime() {
      return this.mode() == CServer.AmmoMode.SLIME;
   }

   public int capacity(int level) {
      return this.chargesPerBall.get() + this.chargesPerLevel.get() * level;
   }

   public static enum AmmoMode {
      SLIME,
      DURABILITY,
      BACKTANK,
      FREE;

      private AmmoMode() {
      }
   }

   public static enum Mounted {
      DISMOUNT,
      STAY,
      DRAG;

      private Mounted() {
      }
   }
}
