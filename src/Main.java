import entity_component_system.query.Commands;
import entity_component_system.entity.Entity;
import entity_component_system.EntityComponentSystem;
import entity_component_system.query.Queries;
import entity_component_system.query.Query1;

public class Main
{
    static class Position
    {
        public float x = 0;
        public float y = 0;
    }

    static class Enemy { }

    static class Player { }

    record Update() { }

    private static void updatePosition(Update update, Commands commands, Query1<Position> query)
    {
        System.out.println("Triggered!");

        query.forEach(position ->
        {
            System.out.println(position.x + " " + position.y);

            position.x++;
            position.y--;
        });
    }

    private static void doublePlayerPosition(Update update, Commands commands, Query1<Position> query)
    {
        System.out.println("Double triggered!");

        query.forEach(position ->
        {
            System.out.println("Double!" + position.x + " " + position.y);

            position.x *= 2;
            position.y *= 2;
        });
    }

    public static void main(String[] args)
    {
        EntityComponentSystem entityComponentSystem = new EntityComponentSystem();

        entityComponentSystem.registerSystem(Update.class, Main::updatePosition, Queries.query(Position.class));
        entityComponentSystem.registerSystem(Update.class, Main::doublePlayerPosition, Queries.query(Position.class).with(Player.class));

        entityComponentSystem.registerEmptySystem(Spawn.class, (u, commands) ->
        {
            System.out.println(u);

            Position position = new Position();

            position.x = 3;
            position.y = 4;

            commands.spawn(position, u == Spawn.Player ? new Player() : new Enemy());

            commands.flushSpawn();
        });

        entityComponentSystem.registerSystem(DespawnPlayer.class, (u, commands, query) ->
                {
                    query.forEach(commands::markForDeath);

                    commands.flushDespawn();
                },
                Queries.query(Entity.class).with(Player.class));

        entityComponentSystem.update(new Update());

        entityComponentSystem.update(Spawn.Player);

        entityComponentSystem.update(new Update());
        entityComponentSystem.update(new Update());
        entityComponentSystem.update(Spawn.Enemy);
        entityComponentSystem.update(new Update());
        entityComponentSystem.update(new Update());
        entityComponentSystem.update(new Update());

        for (int i = 0; i < 30; i++)
        {
            entityComponentSystem.update(new Update());
        }

        entityComponentSystem.update(new DespawnPlayer());

        for (int i = 0; i < 30; i++)
        {
            entityComponentSystem.update(new Update());
        }

    }

    private enum Spawn
    {
        Player,
        Enemy
    }

    private record DespawnPlayer()
    {
    }
}