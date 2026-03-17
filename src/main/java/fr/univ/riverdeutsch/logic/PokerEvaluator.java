package fr.univ.riverdeutsch.logic;

import fr.univ.riverdeutsch.model.Card;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

public class PokerEvaluator implements Serializable {
    private static final long serialVersionUID = 1L;

    public static int calculateFinalWeight(List<Card> hand, List<Card> river) {
        if (hand.isEmpty()) return 0;

        HandType bestHand = detectBestHand(hand, river);


        if (bestHand == HandType.CARRE) return -99;


        List<Card> allCards = new ArrayList<>(hand);
        allCards.addAll(river);
        Map<Integer, Long> countsAll = allCards.stream()
                .collect(Collectors.groupingBy(Card::getRank, Collectors.counting()));


        int handWeight = 0;

        //ici on crée un ensemble qui comprends les cartes qui comptent dans la main pour ne pas les compter dans le poids de la main
        Set<Integer> combinedRanks = new HashSet<>();

        if (bestHand == HandType.FULL) {
            countsAll.forEach((rank, count) -> { if (count >= 2) combinedRanks.add(rank); });
        } else if (bestHand == HandType.BRELAN) {
            countsAll.forEach((rank, count) -> { if (count >= 3) combinedRanks.add(rank); });
        } else if (bestHand == HandType.TWO_PAIRS) {
            countsAll.entrySet().stream()
                    .filter(e -> e.getValue() >= 2)
                    .map(Map.Entry::getKey)
                    .forEach(combinedRanks::add);
        } else if (bestHand == HandType.PAIR) {
            countsAll.forEach((rank, count) -> { if (count >= 2) combinedRanks.add(rank); });
        }

        //On ajoute le poids des cartes qui ne font pas partie de la main ici.
        for (Card c : hand) {
            if (!combinedRanks.contains(c.getRank())) {
                handWeight += c.getRank();
            }
        }

        //là j'applique les bonus de la main détectée.
        return handWeight - bestHand.bonusValue;
    }


    public static int compareEqualScores(List<Card> handP1, List<Card> handP2) {
        if (handP1.isEmpty() && handP2.isEmpty()) {
            return 0; // Match nul
        }
        //on privilégie qui n'a plus de carte
        if (handP1.isEmpty()) return 1;
        if (handP2.isEmpty()) return 2;

        //je cherche la carte la plus basse de la main.
        int minP1 = handP1.stream().mapToInt(Card::getRank).min().orElse(99);
        int minP2 = handP2.stream().mapToInt(Card::getRank).min().orElse(99);

        if (minP1 < minP2) return 1;
        if (minP2 < minP1) return 2;
        return 1;
    }

    public static HandType detectBestHand(List<Card> hand, List<Card> river) {
        List<Card> allCards = new ArrayList<>(hand);
        allCards.addAll(river);

        //on fait un dictionnaire (la clé --> rang, la valeur --> nombre d'occurrences)
        //.stream() pour créer un flux de cartes, .collect() pour collecter les résultats dans une Map,
        //Collectors.groupingBy() pour regrouper les cartes par rang, et Collectors.counting() pour compter le nombre de cartes de chaque rang.
        Map<Integer, Long> counts = allCards.stream()
                .collect(Collectors.groupingBy(Card::getRank, Collectors.counting()));

        //on crée la liste des occurences à partir du diconnaire, puis on trie la liste en ordre décroissant pour faciliter la détection des mains
        List<Long> occurrences = new ArrayList<>(counts.values());
        occurrences.sort(Collections.reverseOrder());


        if (occurrences.contains(4L)) return HandType.CARRE;
        if (occurrences.contains(3L) && occurrences.contains(2L)) return HandType.FULL;
        //voir piur la condition 2 brelans.
        if (occurrences.contains(3L)) return HandType.BRELAN;

        long pairCount = occurrences.stream().filter(count -> count >= 2).count();
        if (pairCount >= 2) return HandType.TWO_PAIRS;
        if (pairCount == 1) return HandType.PAIR;

        return HandType.NONE;
    }

    public enum HandType {
        CARRE(99, "GOD MODE : Immunisé aux attaques"),
        FULL(10, "MEGA REVEAL : Voit 3 cartes"),
        BRELAN(6, "REVEAL : Voit 2 cartes au lieu de 1"),
        TWO_PAIRS(4, "PROTECTED : Le joueur est protégé contre la prochaine attaque"),
        PAIR(2, "PING : Voit la prochaine carte rivière"),
        NONE(0, "Aucun avantage");

        public final int bonusValue;
        private final String powerUp;

        HandType(int bonusValue, String powerUp) {
            this.bonusValue = bonusValue;
            this.powerUp = powerUp;
        }

        public String getPowerUp() {
            return this.powerUp;
        }


    }

}
    

