package entity_component_system.archetype;

import entity_component_system.entity.Entity;
import entity_component_system.EntityComponentSystem;
import entity_component_system.query.Filter;
import entity_component_system.query.Queries;
import entity_component_system.query.With;
import entity_component_system.query.Without;
import entity_component_system.row.Row2;

import java.util.*;
import java.util.stream.Stream;

public class ArchetypeManager
{
    public Map<Class<?>, Integer> classToComponentId = new HashMap<>();
    public List<Class<?>> componentIdToClass = new ArrayList<>();

    public List<Archetype> archetypes = new ArrayList<>();
    public Map<BitSet, Integer> archetypeComponentSetToId = new HashMap<>();
    private final EntityComponentSystem ecs;

    public ArchetypeManager(EntityComponentSystem ecs)
    {
        this.ecs = ecs;
    }

    public int componentId(Class<?> clazz)
    {
        return classToComponentId.computeIfAbsent(clazz, c ->
        {
            int count = componentIdToClass.size();

            componentIdToClass.add(clazz);

            return count;
        });
    }

    public Stream<Archetype> matching(BitSet with, BitSet without)
    {
        return archetypes.stream().filter(archetype -> subsetOf(archetype.componentSignature, with)).filter(archetype -> !archetype.componentSignature.intersects(without));
    }

    public int getOrCreateArchetypeId(BitSet components)
    {
        return archetypeComponentSetToId.computeIfAbsent(components, c ->
        {
            int count = archetypes.size();

            archetypes.add(new Archetype(ecs, c));

            return count;
        });
    }

    public Row2<Integer, Integer> spawn(int entityId, Object ... components)
    {
        List<Integer> componentIds = Arrays.stream(components).map(Object::getClass).map(this::componentId).toList();

        BitSet bitSet = new BitSet();

        componentIds.forEach(bitSet::set);

        var archetypeId = getOrCreateArchetypeId(bitSet);

        var appropriateArchetype = archetypes.get(archetypeId);

        appropriateArchetype.entityIds.add(entityId);

        for (int i = 0; i < componentIds.size(); i++)
        {
            appropriateArchetype.componentMap.get(componentIds.get(i)).add(components[i]);
        }

        return new Row2<>(archetypeId,  appropriateArchetype.entityIds.size() - 1);
    }

    private static <A, B> Stream<Row2<A, B>> zip(Stream<A> left, Stream<B> right)
    {
        Iterator<A> leftIterator = left.iterator();
        Iterator<B> rightIterator = right.iterator();

        return Stream.generate(() ->
        {
            if (leftIterator.hasNext() && rightIterator.hasNext())
            {
                return new Row2<>(leftIterator.next(), rightIterator.next());
            }

            return null;
        }).takeWhile(Objects::nonNull);
    }

    public static boolean subsetOf(BitSet left, BitSet right)
    {
        BitSet copy = (BitSet) left.clone();

        copy.andNot(right);

        return copy.isEmpty();
    }

    <A> boolean bitSetMatches(BitSet left, Queries.Query1Specification<A> querySpecification)
    {
        for (Filter filter : querySpecification.filters)
        {
            switch (filter)
            {
                case With<?> with:
                    if (!left.get(this.componentId(with.type())))
                        return false;
                    break;
                case Without<?> without:
                    if (left.get(this.componentId(without.type())))
                        return false;
            }
        }

        return querySpecification.requirements().allMatch(requirement ->
                requirement == Entity.class || left.get(this.componentId(requirement)));
    }

    public <A> Stream<A> query1(Queries.Query1Specification<A> querySpecification)
    {
        // noinspection unchecked
        return queryBaseStream(querySpecification)
                .flatMap(a ->
                {
                    if (querySpecification.a == Entity.class)
                    {
                        return a.entityIds.stream().map(Entity::new);
                    }

                    return a.componentMap.get(this.componentId(querySpecification.a)).stream();
                })
                .map(x -> (A) x);
    }

    private <A> Stream<Archetype> queryBaseStream(Queries.Query1Specification<A> querySpecification)
    {
        return archetypeComponentSetToId
                .entrySet()
                .stream()
                .filter(x -> bitSetMatches(x.getKey(), querySpecification))
                .map(Map.Entry::getValue).map(this.archetypes::get);
    }

    public <A, B> Stream<Row2<A, B>> query2(Queries.Query2Specification<A, B> querySpecification)
    {
        return archetypeComponentSetToId
                .entrySet()
                .stream()
                .filter(x -> bitSetMatches(x.getKey(), querySpecification))
    }
}
