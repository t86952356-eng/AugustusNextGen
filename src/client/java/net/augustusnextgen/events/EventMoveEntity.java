package net.augustusnextgen.events;

/** Mutable movement event data; the event bus can be attached in the gameplay phase. */
public class EventMoveEntity {
   public MoveEntityPhase phase;
   public static final int ID = 20;
   private double x;
   private double y;
   private double z;
   private boolean cancelled;

   public static void reset(EventMoveEntity event, double x, double y, double z, MoveEntityPhase phase) {
      event.x = x;
      event.y = y;
      event.z = z;
      event.phase = phase;
      event.cancelled = false;
   }

   public double getX() { return this.x; }
   public double getY() { return this.y; }
   public double getZ() { return this.z; }
   public void setX(double x) { this.x = x; }
   public void setY(double y) { this.y = y; }
   public void setZ(double z) { this.z = z; }
   public boolean isCancelled() { return this.cancelled; }
   public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }
}
