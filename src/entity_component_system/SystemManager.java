package entity_component_system;

import entity_component_system.query.Commands;
import entity_component_system.query.Queries;
import entity_component_system.query.Query1;
import entity_component_system.query.Query2;
import entity_component_system.utils.TriConsumer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class SystemManager
{
    Map<Class<?>, List<Consumer<?>>> systems = new HashMap<>();
    private final EntityComponentSystem ecs;
    private final Commands commands;

    public SystemManager(EntityComponentSystem ecs, Commands commands)
    {
        this.ecs = ecs;
        this.commands = commands;
    }

    @SuppressWarnings("unchecked")
    public <TMessage> void trigger(TMessage message)
    {
        switch (systems.get(message.getClass()))
        {
            case List<Consumer<?>> foundSystems:
                foundSystems.forEach(x -> ((Consumer<TMessage>) x).accept(message));
                break;
            case null:
                System.out.printf("No systems registered for that message: %s%n", message);
        }
    }

    @SuppressWarnings("unchecked")
    public <TMessage, A> void registerSystem1(Class<TMessage> messageClass, TriConsumer<TMessage, Commands, Query1<A>> system, Queries.Query1Specification<A> querySpecification)
    {
        systems.computeIfAbsent(messageClass, _ -> new ArrayList<>()).add(msg ->
                system.accept((TMessage) msg, commands, this.ecs.query(querySpecification)));
    }

    @SuppressWarnings("unchecked")
    public <TMessage, A, B> void registerSystem2(Class<TMessage> messageClass, TriConsumer<TMessage, Commands, Query2<A, B>> system, Queries.Query2Specification<A, B> querySpecification)
    {

    }

    @SuppressWarnings("unchecked")
    public <TMessage> void registerEmptySystem(Class<TMessage> messageClass, BiConsumer<TMessage, Commands> system)
    {
        systems.computeIfAbsent(messageClass, _ -> new ArrayList<>()).add(msg -> system.accept((TMessage) msg, commands));
    }
}
