package com.mygame;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;
import com.badlogic.gdx.graphics.Color;

public class Units extends Utils<Units.Unit> {
    @FunctionalInterface
    public interface TriFunction<T, U, V, R> {
        R apply(T t, U u, V v);
    }

    double health;
    double speed;
    double def;
    double atk;
    int team;
    int teams;
    int teamsize;
    double variation;
    double searchrad;   
    int height, width;
    Color[] teamcolors;
    double spdmult = 1;
    int kills = 0;
    int barrier = 1;
    ArrayList<ArrayList<Unit>> troops = new ArrayList<>();

    public Units(int width, int height, int max, double maxHealth, double speed, double def, double atk, int teams, int teamsize, double variation, double searchrad, Color[] teamcolors) {
        super(max);
        this.height = height;
        this.width = width;
        this.health = maxHealth;
        this.speed = speed;
        this.def = def;
        this.atk = atk;
        this.teams = teams;
        this.teamsize = teamsize;
        this.variation = variation;
        this.searchrad = searchrad;
        this.teamcolors = teamcolors;
        
        Random rand = new Random();
        double halfWidth = width / 2.0;
        double halfHeight = height / 2.0;

        for (int team = 0; team < 4; team++) {
            this.troops.add(new ArrayList<Unit>());

            // Determine quadrant origin for this team
            double baseX = (team % 2 == 0) ? 0 : halfWidth;
            double baseY = (team / 2 == 0) ? halfHeight : 0;

            for (int j = 0; j < this.teamsize; j++) {
                // Random position within the quadrant
                double x = baseX + rand.nextDouble() * halfWidth;
                double y = baseY + rand.nextDouble() * halfHeight;

                Type t = Type.values()[rand.nextInt(Type.values().length)];
                Unit temp = new Unit(N(x, y), 10, t, team);
                troops.get(team).add(temp);
                Insert(temp);
            }
        }


    }

    public void boost() {
        for (Unit u : this.points) {
            u.atk *= 1.5;
            u.speed *= 1.5;
            u.def *= 0.8;
        }
    }
    public void Draw(ShapeRenderer rend) {
        for (Unit u : this.points) {
            u.Draw(rend);
        }
    }

    public boolean Move(double dt) {
        System.out.printf("teams: ");
        for (int i = 0; i < 4; i++) {
            System.out.printf("%d ", this.troops.get(i).size());
        }
        System.out.print("\n");
        for (int i = 0; i < points.size(); i++) {
            Unit u = points.get(i);
            u.type.onTick(u, Units.this, dt);
            u.type.move(u, Units.this, dt);
            
        }
        for (Unit u : points) {
            u.type.collide(u, Units.this);
        }
        if (this.kills > (this.teamsize / 10) * this.barrier) {
            boost();
            this.kills = 0;
            this.barrier ++;
        }
        return true;
    }

    public class Unit implements Utils.Entity<Unit> {
        Type type;
        boolean nuke = false;
        int team;
        double rad;
        Vec pos;
        Quadtree<Unit> par;
        double atk, def, speed, health;
        List<Type> preferred;
        int buff = 0;

        private double varied(double base, double scale) {
            return base * (1 + scale * (Math.random() - 0.5));
        }

        Unit(Vec pos, double rad, Type t, int team) {
            this.pos = pos;
            this.rad = rad;
            this.type = t;
            this.team = team;

            double scale = Units.this.variation;
            List<Double> mults = this.type.mults();

            this.health = varied(Units.this.health * mults.get(0), scale);
            this.atk    = varied(Units.this.atk    * mults.get(1), scale);
            this.speed  = varied(Units.this.speed  * mults.get(2), scale);
            this.def    = varied(Units.this.def    * mults.get(3), scale);
            this.preferred = this.type.Preffered();
        }

        public Vec getPos() {return this.pos;};
        public Double getRad() {return this.rad;};
        public Quadtree<Unit> getPar() {return this.par;};
        public void setPar(Quadtree<Unit> par) {this.par = par;}


        public List<Unit> search(List<Type> preffered, double rad, Unit t) {
            List<Unit> temp = CircleSearch(this.pos, rad);
            if (temp.isEmpty()) return null;

            List<Unit> filtered = new ArrayList<>();
            for (Unit u : temp) {
                if (preferred.contains(u.type) && t.team != u.team) {
                    filtered.add(u);
                }
            }
            return filtered.isEmpty() ? null : filtered;
        }

        @Override
        public void Draw(ShapeRenderer rend) {
            float x = (float)this.pos.x, y = (float) this.pos.y, rad = (float)this.rad;
            rend.setColor(this.type.getColor());
            rend.circle(x,y,rad);
            rend.setColor(Units.this.teamcolors[this.team]);
            rend.circle(x,y, (float) (rad /2));
        }

    }

    enum Type {
        DAMAGE {
            @Override
            public void onAttack(Unit self, Unit target, Units units) {
                // Custom behavior for DAMAGE type
                double atk = (self.atk + self.buff) * this.Effect(target.type);
                atk = Math.max(atk, 0.7);

                boolean killed = target.type.onHit(target, self, atk, units);
                if (killed) {
                    this.onKill(self, units);
                }
            }
            
            @Override 
            public void onKill(Unit self, Units units) {
                self.atk *= 1.1;
            }
        },
        SUMMON {
            @Override 
            public void onKill(Unit self, Units units) {
                if (Math.random() > 0.9) {
                    Unit temp = units.new Unit(units.N(Math.random() * units.width, Math.random() * units.height), 10, self.type, self.team);
                    temp.atk = self.atk;
                    temp.def = self.def * 0.2;
                    temp.speed = self.speed * 2;
                    temp.health = self.health * 0.2;
                    units.troops.get(self.team).add(temp);
                    units.Insert(temp);
                }
            }
        },
        DEFEND {
            @Override
            public boolean onHit(Unit self, Unit attacker, double atk, Units units) {
                self.health -= atk;
                attacker.health -= atk * 0.5;
                if (attacker.health <= 0 && attacker.type != Type.SACRIFICE) attacker.type.onDeath(attacker, units);
                
                boolean death = self.health <= 0;
                if (death) {
                    this.onDeath(self, units);
                    return true;
                }
                return false;
            }
        },
        ENHANCE {
            public void onTick(Unit self, Units units, double dt) {
                List<Unit> near = units.CircleSearch(self.pos, self.rad);
                if (near == null) return;
                for (Unit u : near) {
                    if ( u.team == self.team) {
                        u.buff += 0.15 * dt;
                    }
                }
            }
        },
        SACRIFICE {
            public boolean onHit(Unit self, Unit attacker, double atk, Units units) {
                self.health -= atk;
                self.atk *= 2;
                boolean death = self.health <= 0;
                if (death) {
                    this.onDeath(self, units);
                    return true;
                }
                return false;
            } 

            public void onDeath(Unit self, Units units) {
                units.troops.get(self.team).remove(self);
                units.Remove(self);
                self.atk *= 3;
                List<Unit> near = units.CircleSearch(self.pos, self.rad);
                if (near == null) return;
                for (Unit u : near) {
                    if (self.nuke || u.team != self.team) {
                        this.onAttack(self, u, units);
                    }
                }
                units.kills++;
            }
        };

        private static EnumMap<Type, List<Type>> preffered = new EnumMap<>(Type.class);

        static {
            preffered.put(DAMAGE, List.of(DAMAGE,SUMMON));
            preffered.put(SUMMON, List.of(SUMMON,DEFEND,ENHANCE));
            preffered.put(DEFEND, List.of(DAMAGE,SUMMON,SACRIFICE));
            preffered.put(ENHANCE, List.of(DAMAGE,SUMMON,DEFEND,ENHANCE));
            preffered.put(SACRIFICE, List.of(DAMAGE,SUMMON,DEFEND,ENHANCE,SACRIFICE));
        }

        public static EnumMap<Type, Color> Colors = new EnumMap<>(Type.class); 

        static {
            Colors.put(DAMAGE, Color.RED);
            Colors.put(SUMMON, Color.PURPLE);
            Colors.put(DEFEND, Color.BLUE);
            Colors.put(ENHANCE, Color.GREEN);
            Colors.put(SACRIFICE, Color.BLACK);
        }

        public Color getColor() {
            return Colors.get(this);
        }

        public List<Type> Preffered() {
            return preffered.get(this);
        }

        private static EnumMap<Type, List<Double>> stats = new EnumMap<>(Type.class);

        static {
    //             health, attack, speed, defense
            stats.put(DAMAGE,    List.of(0.7, 1.4, 1.2, 1.1)); 
            stats.put(SUMMON,    List.of(1.3, 0.9, 0.8, 0.6)); 
            stats.put(DEFEND,    List.of(2.0, 0.5, 0.6, 1.2)); 
            stats.put(ENHANCE,   List.of(1.0, 0.4, 1.7, 0.5)); 
            stats.put(SACRIFICE, List.of(0.5, 1.3, 1.0, 0.2));
        }


        public List<Double> mults() {
            return stats.get(this);
        }

        private static EnumMap<Type, EnumMap<Type, Double>> mult = new EnumMap<>(Type.class);

        static {
            for (Type t : Type.values()) {
                mult.put(t, new EnumMap<>(Type.class));
            }

            mult.get(DAMAGE).put(SUMMON, 1.6);
            mult.get(DAMAGE).put(DEFEND, 0.4);
            mult.get(DAMAGE).put(ENHANCE, 1.2);
            mult.get(DAMAGE).put(SACRIFICE, 1.0);

            mult.get(SUMMON).put(DAMAGE, 0.7);
            mult.get(SUMMON).put(DEFEND, 1.4);
            mult.get(SUMMON).put(ENHANCE, 1.4);
            mult.get(SUMMON).put(SACRIFICE, 0.8);

            mult.get(DEFEND).put(DAMAGE, 2.0);
            mult.get(DEFEND).put(SUMMON, 1.1);
            mult.get(DEFEND).put(ENHANCE, 0.6);
            mult.get(DEFEND).put(SACRIFICE, 0.7);

            mult.get(ENHANCE).put(DAMAGE, 0.8);
            mult.get(ENHANCE).put(SUMMON, 1.0);
            mult.get(ENHANCE).put(DEFEND, 1.8);
            mult.get(ENHANCE).put(SACRIFICE, 0.9);

            mult.get(SACRIFICE).put(DAMAGE, 2.5);
            mult.get(SACRIFICE).put(SUMMON, 2.0);
            mult.get(SACRIFICE).put(DEFEND, 1.5);
            mult.get(SACRIFICE).put(ENHANCE, 2.2);
            mult.get(SACRIFICE).put(SACRIFICE, 2.0);



            // SACRIFICE always high-risk/high-reward
        }

        public double Effect(Type def) {
            if (this == SACRIFICE) {
                return Math.random() * 2; 
            }
            return mult.get(this).getOrDefault(def, Math.random() * 1.9);
        }

        public void onAttack(Unit self, Unit target, Units units) {
            double atk = (self.atk + self.buff) * this.Effect(target.type);
            atk -= Math.min(target.def + target.buff, atk * 0.5);
            atk = Math.max(atk, 0.5);

            boolean killed = target.type.onHit(target, self, atk, units);
            if (killed) {
                this.onKill(self, units);
            }
        }

        public boolean onHit(Unit self, Unit attacker, double atk, Units units) {
            self.health -= atk;
            boolean death = self.health <= 0;
            if (death) {
                this.onDeath(self, units);
                return true;
            }
            return false;
        }

        public void onDeath(Unit self, Units units) {
            units.troops.get(self.team).remove(self);
            units.Remove(self);
            units.kills++;
        }

        public void onKill(Unit self, Units units) {
        }

        public void onTick(Unit self, Units units, double dt) {

        }

        public void collide(Unit self, Units units) {
            List<Unit> temp = units.CircleSearch(self.pos, self.rad);
            for (Unit u : temp) {
                if (u != self) {
                    Vec diff = units.Sub(u.pos, self.pos);
                    Vec mtv = units.Mul(units.Norm(diff),  10);
                    u.pos = units.Add(u.pos, mtv);
                    self.pos = units.Sub(self.pos, mtv);
                }
            }
        }

        public boolean move(Unit self, Units units, double dt) {
            List<Unit> found = new ArrayList<>();

            
            List<Type> types = List.of(Type.values());
            List<Unit> results = self.search(types, units.searchrad, self);
            if (results != null && !results.isEmpty()) {
                found.addAll(results);
            }
            
            // Fallback to random enemy unit
            if (found.isEmpty()) {
                List<Integer> availableTeams = new ArrayList<>();
                for (int i = 0; i < units.teams; i++) {
                    if (i != self.team && units.troops.get(i) != null && !units.troops.get(i).isEmpty()) {
                        availableTeams.add(i);
                    }
                }

                if (!availableTeams.isEmpty()) {
                    int teamIndex = availableTeams.get((int) (Math.random() * availableTeams.size()));
                    ArrayList<Unit> troops = units.troops.get(teamIndex);
                    found.add(troops.get((int) (Math.random() * troops.size())));
                } else {
                    return false; // No valid opponents
                }
            }

            Unit best = found.get(0);
            double bestDist = units.Dist(self.pos, best.pos);

            for (int i = 1; i < found.size(); i++) {
                Unit candidate = found.get(i);
                double dist = units.Dist(self.pos, candidate.pos);
                if (dist < bestDist) {
                    best = candidate;
                    bestDist = dist;
                }
            }
            
            if (bestDist < self.rad + best.rad || (self.type == Type.SUMMON && bestDist < self.rad * 5)) {
                self.type.onAttack(self, best, units);
            }

            // Move toward best target
            self.pos = units.Clamp(units.Add(self.pos, units.Mul(units.Mul(units.Norm(units.Sub(best.pos, self.pos)), self.speed + self.buff), dt)), units.N(), units.N(units.width, units.height));

            

            if (self.buff > 0) self.buff *= 0.5;
            return true;
        }
    }
}
