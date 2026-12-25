package decklike;

import decklike.entity.Card;
import decklike.entity.Entity;
import org.apache.commons.rng.RestorableUniformRandomProvider;

import java.util.Comparator;
import java.util.List;
import java.util.ListIterator;

public class MathUtil {
    public static double round(double value, int precision) {
        int scale = (int)Math.pow(10, precision);
        return (double)Math.round(value*scale)/scale;
    }

    public static List<?> shuffle(List<?> list, RestorableUniformRandomProvider rand) {
        int size = list.size();
        if (size >= 5) {
            Object[] arr = list.toArray();

            for(int i = size; i > 1; --i) {
                swap(arr, i - 1, rand.nextInt(i));
            }

            ListIterator it = list.listIterator();

            for(Object e : arr) {
                it.next();
                it.set(e);
            }
        } else {
            for(int i = size; i > 1; --i) {
                swap(list, i - 1, rand.nextInt(i));
            }
        }
        return list;
    }

    public static void swap(List list, int i, int i2) {
        list.set(i, list.set(i, list.get(i2)));
    }

    private static void swap(Object[] arr, int i1, int i2) {
        Object tmp = arr[i1];
        arr[i1] = arr[i2];
        arr[i2] = tmp;
    }

    /**
     * Converts a grid position into a readable set of coordinates.
     * @param pos The grid position. This value is assumed positive.
     * @return An array of three shorts, representing xy.
     */
    public static short[] toCoordsXY(int pos, int xBound) {
        return new short[]{(short)(pos%xBound), (short)(pos/xBound)};
    }

    /**
     * Converts coordinate position to an indexed position.
     * @return An indexed position according to the provided coordinates and bounds.
     */
    public static int toIndexedPos(int x, int y, int xBound) {
        return (y*xBound)+x;
    }

    public static int getDistance(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    public static int getDistance(int pos1, int pos2, int worldLength) {
        return Math.max(
                Math.abs(pos1%worldLength - pos2%worldLength),
                Math.abs(pos1/worldLength - pos2/worldLength)
        );
    }

    public static int getDistance(Entity ent1, Entity ent2) {
        return Math.max(Math.abs(ent1.x - ent2.x), Math.abs(ent1.y - ent2.y));
    }

    public static void sortCards(List<Card> cards) {
        cards.sort(Comparator.comparing(c-> c.suit() == 0 ? -999999 : c.suit()*-1000-c.pip()));
    }
}
