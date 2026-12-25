package decklike.entity;

import org.apache.commons.rng.RestorableUniformRandomProvider;
import org.apache.logging.log4j.LogManager;

import java.lang.reflect.InvocationTargetException;
import java.util.*;

public final class EntityRegistry {
    private final LinkedHashSet<Entity> entities = new LinkedHashSet<>();

    /**
     * Append a entity to registry.
     * @param entity The entity to append.
     */
    public void registerEntity(Entity entity) {
        boolean register = true;
        for(Entity toCompare : entities) {
            if(toCompare.id.equals(entity.id)) {
                LogManager.getLogger().warn(entity.id, "{} conflicts with another ID! It will not be registered.");
                register = false;
                break;
            }
        }
        if(register) {
            entities.add(entity);
        }
    }

    public Entity fromId(String id) {
        for(Entity entity : entities) {
            if(id.equals(entity.id)) {
                try {
                    List<Card> newInventory = new ArrayList<>();
                    for(Card card : entity.inventory) {
                        newInventory.add(new Card(card.pip(), card.suit()));
                    }
                    return entity.getClass().getDeclaredConstructor(String.class, String.class, List.class).newInstance(entity.id, entity.tile, newInventory);
                } catch(InstantiationException|NoSuchMethodException|InvocationTargetException|
                        IllegalAccessException e) {
                    throw new RuntimeException(e);
                }
            }
        }
        return null;
    }

    /**
     * Returns a position-sorted set of all objects in this registry.
     * @return Set of all registered objects.
     */
    public Set<Entity> getRegistryItems() {
        return new LinkedHashSet<>(entities.stream().map(c -> {
            try {
                List<Card> newInventory = new ArrayList<>();
                for(Card card : c.inventory) {
                    newInventory.add(new Card(card.pip(), card.suit()));
                }
                return c.getClass().getDeclaredConstructor(String.class, String.class, List.class).newInstance(c.id, c.tile, newInventory);
            } catch(InstantiationException|InvocationTargetException|NoSuchMethodException|IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }).toList());
    }

    public List<Entity> getShuffledRegistryItems(RestorableUniformRandomProvider rand) {
        int size = getSize();
        List<Entity> list = new ArrayList<>(entities);
        Entity[] array = list.toArray(Entity[]::new);

        for(int i = size; i > 1; --i) {
            swap(array, i-1, rand.nextInt(i));
        }

        ListIterator<Entity> it = list.listIterator();
        for(Entity e : array) {
            it.next();
            it.set(e);
        }

        return list;
    }

    private static void swap(Entity[] array, int i1, int i2) {
        Entity tmp = array[i1];
        array[i1] = array[i2];
        array[i2] = tmp;
    }

    public int getSize() {
        return entities.size();
    }
}
