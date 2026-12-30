package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.function.DoubleConsumer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class Swing {
   static double reelRate = 1.0;
   static double topSpeed = 1.0;
   static double airControl = 1.0;
   static double vaultPower = 1.0;
   static double rappel = 1.0;
   static double pump = 1.0;
   static double swingSpeed = 1.3;
   static double catchKeep = 0.95;
   static boolean sneakLowers = true;
   private static boolean pumpRoom = true;
   static Swing.Tune tune = new Swing.Tune(0.88, 0.2, 0.055, 0.33, 0.087, 0.68, 0.979, 0.056, 0.068, 0.984, 1.05, 0.3, 1.7);
   private static final int SETTLED = 2;
   private static final double LOWER = 0.12;
   private static final double SWING_DRAG = 0.999;
   private static final double STILL = 0.08;
   private static final double WIND = 0.05;
   private static final double KICK = 0.15;
   private static final double BOTTOM = 0.94;
   private static final double OUT = 0.82;
   private static final double CLEAR = 1.5;
   private static final double ARRIVE = 0.4;
   static double give = 0.3;
   private static final double FLING_LOW = 0.35;
   private static final double FLING_TOP = 1.6;
   private static final double LIFT = 0.2;
   private static final double DRAW = 0.1;
   private static final double AIMED = 0.4;

   Swing() {
   }

   static Vec3 vault(Vec3 v, Swing.Hook[] hooks) {
      double leap = Math.max(hooks[0].leap, hooks[1].leap);
      double boost = 1.0 + (tune.vaultBoost - 1.0) * vaultPower;
      return new Vec3(v.x * boost, v.y + tune.vaultUp * leap * vaultPower, v.z * boost);
   }

   static Vec3 bumped(Swing.Body p, Vec3 v, DoubleConsumer impact) {
      Vec3 moved = p.moved;
      if (p.wall) {
         double lost = v.horizontalDistance() - moved.horizontalDistance();
         if (lost > 0.95F) {
            impact.accept(lost);
         }

         v = new Vec3(Math.abs(moved.x) < Math.abs(v.x) * 0.5 ? 0.0 : v.x, v.y, Math.abs(moved.z) < Math.abs(v.z) * 0.5 ? 0.0 : v.z);
      }

      if (p.floor) {
         v = new Vec3(v.x, 0.0, v.z);
      }

      return v;
   }

   static Vec3 fly(Swing.Body p, Swing.Keys keys, Vec3 v, Vec3 rope, boolean dual) {
      v = v.add(0.0, rope != null ? -tune.gravity : -0.08, 0.0).scale(tune.airDrag);
      Vec3 wish = new Vec3(keys.left, 0.0, keys.forward);
      if (wish.lengthSqr() > 0.01) {
         wish = wish.normalize();
         float yaw = (float)(-Math.toRadians(p.yaw));
         Vec3 push = wish.yRot(yaw);
         if (dual) {
            push = new Vec3(wish.x, 0.0, 0.0).yRot(yaw).add(p.look.scale(wish.z));
         } else if (rope != null) {
            push = push.subtract(rope.scale(push.dot(rope)));
         }

         v = v.add(push.scale((dual ? 0.075 : (rope != null ? (keys.sneak ? (pumpRoom ? 0.06 * pump : 0.0) : 0.045) : 0.028)) * airControl));
      }

      double max = tune.max * topSpeed;
      return v.lengthSqr() > max * max ? v.normalize().scale(max) : v;
   }

   static Vec3 kick(Swing.Body p, Swing.Hook[] hooks, Vec3 v) {
      boolean dual = hooks[0].hooked && hooks[1].hooked;
      Swing.Hook s = hooks[0].hooked ? hooks[0] : hooks[1];
      if (!dual && s.hooked && s.taut != 0.0F && pumpRoom && !(pump <= 0.0)) {
         Vec3 down = p.centre().subtract(s.rope.pivot()).normalize();
         Vec3 flat = v.multiply(1.0, 0.0, 1.0);
         if (!s.kicked && !(-down.y < 0.94) && !(flat.lengthSqr() < 1.0E-4)) {
            s.kicked = true;
            return v.add(flat.normalize().scale(0.15 * pump));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static Vec3 redirect(Vec3 v, Vec3 want, double rate) {
      double speed = v.length();
      if (speed < 0.2) {
         return v;
      } else {
         Vec3 turned = v.scale(1.0 / speed).lerp(want, rate);
         return turned.lengthSqr() < 1.0E-4 ? v : turned.normalize().scale(speed);
      }
   }

   static Swing.Out step(Swing.Body p, Swing.Hook[] hooks, Vec3 velocity, Swing.Keys keys, DoubleConsumer impact) {
      Vec3 centre = p.centre();
      boolean dual = hooks[0].hooked && hooks[1].hooked;
      boolean reeling = !keys.sneak;
      Vec3 sum = Vec3.ZERO;
      int pulls = 0;
      double nearest = 1000.0;
      double grip = 1.0;
      Vec3 braking = Vec3.ZERO;
      double top = 0.0;
      double accel = 0.0;
      Vec3 fling = Vec3.ZERO;
      boolean drawing = false;
      Vec3 wish = new Vec3(keys.left, 0.0, keys.forward);
      wish = wish.lengthSqr() > 0.01 ? wish.normalize().yRot((float)(-Math.toRadians(p.yaw))) : Vec3.ZERO;

      for (Swing.Hook s : hooks) {
         if (s.hooked) {
            s.overOld = s.over;
            double dist = centre.distanceTo(s.rope.pivot());
            if (!reeling) {
               if (!s.swinging) {
                  s.length = Math.clamp(s.rope.wrapped() + dist, 1.5, Math.max(1.5, s.reach));
                  s.drawn = 0.0;
               }

               s.swinging = true;
               s.flowing = 0;
               if (centre.subtract(s.rope.pivot()).normalize().y > -0.82) {
                  s.kicked = false;
               }

               boolean above = centre.y > s.rope.pivot().y;
               boolean lowering = s.paying > 0.0 && velocity.horizontalDistance() < 0.08;
               s.still = (velocity.length() < 0.08 || lowering) && !p.onGround ? s.still + 1 : 0;
               Vec3 off = centre.subtract(s.rope.pivot()).multiply(1.0, 0.0, 1.0);
               boolean under = off.length() < 0.35 * dist;
               boolean settled = s.still > (under ? 2 : 10);
               boolean back = !p.onGround && velocity.length() < 0.25 && give > 0.0 && (under ? keys.forward < 0.0F : wish.dot(off.normalize()) > 0.5);
               if (back && s.over < s.reach * give) {
                  drawing = true;
                  s.paying = 0.0;
                  s.drawn += 0.1;
                  s.length += 0.1;
               } else if (sneakLowers && settled && above) {
                  s.paying = 0.0;
                  s.length = Math.max(1.5, s.length - 0.05);
               } else if (sneakLowers && settled) {
                  s.paying = Math.min(0.18 * rappel, s.paying + 0.06);
                  double most = s.reach * (1.0 + give);
                  double paid = Math.min(most, s.length + s.paying);
                  s.paying = Math.max(0.0, paid - s.length);
                  s.length = paid;
               } else {
                  s.paying = 0.0;
               }

               double walked = Math.max(0.0, s.rope.wrapped() + dist - s.length);
               if (!p.onGround && walked > 0.05 && give > 0.0) {
                  s.drawn += walked;
                  s.length += walked;
               }

               s.over = s.drawn + Math.max(0.0, s.rope.wrapped() + dist - s.length) + Math.max(0.0, s.length - s.drawn - s.reach);
               s.snapped = give > 0.0 && s.over >= s.reach * give - 0.001;
               s.pulling = 0;
            } else {
               if (s.over > 0.4) {
                  double drawn = give > 0.0 ? Math.min(1.0, s.over / (s.reach * give)) : 1.0;
                  double speed = 0.35 + 1.25 * drawn;
                  fling = fling.add(s.rope.pivot().subtract(centre).normalize().scale(speed).add(0.0, 0.2 * speed, 0.0));
                  s.flung = true;
               }

               s.over = s.drawn = 0.0;
               if (s.swinging) {
                  s.flowing = 8;
                  s.arrived = false;
               } else if (s.flowing > 0) {
                  s.flowing--;
               }

               s.swinging = false;
               s.still = 0;
               s.paying = 0.0;
               if (dist < 2.0 && s.rope.points.size() > 1) {
                  s.rope.pop();
                  dist = centre.distanceTo(s.rope.pivot());
               }

               boolean cornered = s.rope.points.size() > 1;
               Ride ride = cornered ? Ride.PULL : s.ride;
               boolean loose = dual && !s.arrived || ride.kind() == Ride.Kind.LAND;
               double shortest = ride.kind() == Ride.Kind.HANG ? ride.stop() : 1.5;
               s.length = Math.max(shortest, loose ? s.rope.wrapped() + dist + 1.5 : Math.min(s.length, s.rope.wrapped() + dist));
               Vec3 to = ride.goal(s.rope.pivot(), centre).subtract(centre);
               double left = to.length();
               boolean wasArrived = s.arrived;
               if (left <= ride.stop() || ride.kind() == Ride.Kind.LAND && to.y <= 0.3 && to.horizontalDistance() <= ride.stop()) {
                  s.arrived = true;
               }

               if (s.arrived && !wasArrived && left > 1.0E-6) {
                  braking = braking.add(to.scale(1.0 / left));
               } else if (left > ride.stop() + 1.5) {
                  s.arrived = false;
               }

               if (!s.arrived) {
                  sum = sum.add(to.scale(1.0 / left));
                  top += ride.top() * tune.top * reelRate;
                  grip = Math.max(grip, s.grip);
                  accel += ride.accel() * tune.accel * s.grip * reelRate;
                  pulls++;
                  nearest = Math.min(nearest, left);
                  s.pulling++;
                  s.work = 1.0F;
               }
            }
         }
      }

      Vec3 dir = sum.lengthSqr() > 1.0E-4 ? sum.normalize() : Vec3.ZERO;
      if (p.gliding) {
         Vec3 glide = p.delta;
         boolean tug = pulls > 0 && glide.dot(dir) < (dual ? 1.6 : 1.3);
         if (tug) {
            glide = glide.add(dir.scale(0.09 * pulls));
         }

         for (Swing.Hook sx : hooks) {
            sx.taut = reeling ? 1.0F : 0.0F;
         }

         return new Swing.Out(glide, glide, tug);
      } else {
         Vec3 carry = Vec3.ZERO;

         for (Swing.Hook h : hooks) {
            if (h.hooked) {
               carry = carry.add(h.carry.scale(dual ? 0.5 : 1.0));
            }
         }

         boolean walking = p.onGround && !reeling;
         Swing.Hook one = hooks[0].hooked ? hooks[0] : hooks[1];
         Vec3 rope = one.rope.pivot();
         double g = tune.gravity * swingSpeed;
         double high = Math.max(1.5, one.length - one.rope.wrapped());
         pumpRoom = 0.5 * velocity.lengthSqr() + g * (high + centre.y - rope.y) < g * high;
         Vec3 v = walking
            ? p.delta
            : fly(
               p,
               drawing ? new Swing.Keys(0.0F, 0.0F, true) : keys,
               bumped(p, velocity, impact).subtract(carry),
               dual ? dir : rope.subtract(centre).normalize(),
               dual
            );
         v = v.add(fling);
         if (braking.lengthSqr() > 1.0E-4) {
            Vec3 on = braking.normalize();
            double along = v.dot(on);
            if (along > 0.4) {
               v = v.subtract(on.scale(along - 0.4));
            }
         }

         boolean winding = false;
         if (reeling) {
            if (pulls > 0) {
               double strength = Math.min(1.0, sum.length());
               int held = Math.max(hooks[0].hooked ? hooks[0].pulling : 0, hooks[1].hooked ? hooks[1].pulling : 0);
               double speed = Math.min(
                     top / pulls * (dual ? 1.37 : 1.0), (dual ? tune.dualStart + held * tune.dualRamp : tune.start + held * tune.ramp) * reelRate
                  )
                  * strength
                  * grip;
               speed = Math.min(speed, (0.3 + nearest * 0.16) * grip * reelRate);
               boolean flowing = hooks[0].hooked && hooks[0].flowing > 0 || hooks[1].hooked && hooks[1].flowing > 0;
               if (!flowing) {
                  v = v.length() > speed && nearest < 4.0 ? v.scale(0.85) : v;
                  v = redirect(v, dir.add(p.look).normalize(), dual ? 0.13 : 0.06);
               }

               double along = v.dot(dir);
               if (along < speed) {
                  v = v.add(dir.scale(Math.min(accel / pulls * (dual ? 1.4 : 1.0), speed - along)));
               }

               boolean swingy = !dual && one.ride.kind() == Ride.Kind.SWING;
               double up = Math.clamp((dir.y + 0.95) / 0.25, 0.0, 1.0);
               v = v.scale(tune.drag).add(0.0, walking ? 0.0 : (dual ? tune.gravity : (swingy ? 0.038 : tune.lift)) * up, 0.0);
               boolean steering = keys.left != 0.0F || keys.forward != 0.0F;
               Vec3 sway = v.subtract(dir.scale(v.dot(dir))).multiply(1.0, 0.0, 1.0);
               if (!flowing) {
                  v = v.subtract(sway.scale((steering ? 0.025 : 0.07) * (dual ? 0.5 : 1.0)));
               }

               winding = true;
            } else if (one.ride.kind() == Ride.Kind.HANG) {
               double yaw = Math.toRadians(p.yaw);
               double side = dual ? 0.0 : one.hand;
               Vec3 underx = one.rope.pivot().subtract(-Math.cos(yaw) * side, one.ride.stop(), -Math.sin(yaw) * side).subtract(centre);
               v = v.scale(0.8).add(underx.scale(0.1));
            } else if (one.ride.kind() == Ride.Kind.LAND) {
               v = new Vec3(v.x * 0.6, Math.min(v.y, 0.0), v.z * 0.6);
            } else {
               v = new Vec3(v.x * 0.94, v.y, v.z * 0.94);
            }
         } else if (!walking && !dual) {
            v = v.scale(0.999 / tune.airDrag);
            v = v.add(0.0, -tune.gravity * (swingSpeed - 1.0), 0.0);
         }

         Vec3 pull = Vec3.ZERO;

         for (Swing.Hook sx : hooks) {
            if (sx.hooked) {
               Vec3 pivot = sx.rope.pivot();
               double length = Math.max(1.0, sx.length - sx.rope.wrapped());
               Vec3 next = centre.add(v).subtract(pivot);
               double far = next.length();
               boolean rigid = !reeling && !walking && sx.taut == 1.0F && next.y < 0.0 && far > length - 0.5;
               boolean taut = far > length || rigid;
               if (taut && walking && give > 0.0) {
                  Vec3 out = next.scale(1.0 / far);
                  double away = v.dot(out);
                  double strain = Math.clamp((far - length) / (sx.reach * give), 0.0, 1.0);
                  if (away > 0.0) {
                     v = v.subtract(out.scale(away * (0.35 + 0.6 * strain)));
                  }

                  sx.taut = 1.0F;
               } else {
                  if (taut) {
                     Vec3 out = next.scale(1.0 / far);
                     double away = v.dot(out) - sx.paying;
                     if (!reeling && !walking && !dual && sx.paying == 0.0) {
                        Vec3 r = centre.subtract(pivot);
                        r = r.lengthSqr() > 1.0E-6 ? r.normalize() : out;
                        Vec3 alongx = v.subtract(r.scale(v.dot(r)));
                        double speedx = alongx.length();
                        if (speedx * speedx / length - tune.gravity * swingSpeed * r.y <= 0.0) {
                           sx.taut = 0.0F;
                        } else {
                           if (sx.taut == 0.0F && away > 0.2) {
                              speedx *= catchKeep;
                           }

                           Vec3 next2 = r;
                           if (speedx > 1.0E-6) {
                              Vec3 t = alongx.scale(1.0 / speedx);
                              double turn = speedx / length;
                              next2 = r.scale(Math.cos(turn)).add(t.scale(Math.sin(turn)));
                              v = t.scale(Math.cos(turn)).subtract(r.scale(Math.sin(turn))).scale(speedx);
                           } else {
                              v = Vec3.ZERO;
                           }

                           pull = pull.add(pivot.add(next2.scale(length)).subtract(centre).subtract(v));
                           sx.taut = 1.0F;
                        }
                        continue;
                     }

                     if (away > 0.0) {
                        double speedx = v.length();
                        v = v.subtract(out.scale(away));
                        if (sx.taut == 1.0F && reeling && !sx.arrived && v.lengthSqr() > 1.0E-4) {
                           v = v.normalize().scale(speedx);
                        }
                     }

                     double over = centre.distanceTo(pivot) - length;
                     if (over > 0.0) {
                        pull = pull.add(pivot.subtract(centre).normalize().scale(Math.min(over * 0.25, 0.45)));
                     }
                  }

                  sx.taut = !taut && !reeling ? 0.0F : 1.0F;
               }
            }
         }

         Vec3 kept = walking ? v : v.add(carry);
         return new Swing.Out(kept, kept.add(pull), winding);
      }
   }

   record Body(Vec3 pos, Vec3 moved, float height, boolean onGround, boolean wall, boolean floor, float yaw, Vec3 look, Vec3 delta, boolean gliding) {
      static Swing.Body of(Player p) {
         return new Swing.Body(
            p.position(),
            new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo),
            p.getBbHeight(),
            p.onGround(),
            p.horizontalCollision,
            p.verticalCollision,
            p.getYRot(),
            p.getLookAngle(),
            p.getDeltaMovement(),
            p.isFallFlying()
         );
      }

      Vec3 centre() {
         return this.pos.add(0.0, this.height / 2.0F, 0.0);
      }
   }

   static class Hook {
      public boolean hooked;
      public float taut;
      public float work;
      double length;
      double reach = 24.0;
      double grip = 1.0;
      double leap = 1.0;
      final Rope rope = new Rope();
      int pulling;
      private double paying;
      Ride ride = Ride.PULL;
      Vec3 carry = Vec3.ZERO;
      boolean swinging;
      boolean kicked;
      double hand;
      int still;
      int flowing;
      double drawn;
      double over;
      double overOld;
      boolean snapped;
      boolean flung;
      boolean arrived;

      Hook() {
      }

      void latch(Vec3 anchor, Vec3 centre, boolean direct) {
         this.hooked = true;
         this.swinging = this.kicked = false;
         this.still = this.flowing = 0;
         this.drawn = this.over = this.overOld = 0.0;
         this.snapped = this.flung = this.arrived = false;
         this.pulling = direct ? 5 : 0;
         this.rope.start(anchor, centre);
         this.length = Math.max(1.5, centre.distanceTo(anchor));
      }
   }

   record Keys(float forward, float left, boolean sneak) {
   }

   record Out(Vec3 velocity, Vec3 move, boolean pulling) {
   }

   record Tune(
      double top,
      double start,
      double ramp,
      double dualStart,
      double dualRamp,
      double accel,
      double drag,
      double lift,
      double gravity,
      double airDrag,
      double vaultBoost,
      double vaultUp,
      double max
   ) {
   }
}
