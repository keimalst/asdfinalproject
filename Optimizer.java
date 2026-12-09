import java.util.*;

public class Optimizer {

    public static class PathResult {
        public List<String> path;
        public double totalCost;

        public PathResult(List<String> path, double totalCost) {
            this.path = path;
            this.totalCost = totalCost;
        }
    }

    public static PathResult findCheapestFlight(Map<String, List<Models.TransportEdge>> graph,
                                                String start, String goal) {
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();

        for (String v : graph.keySet()) {
            dist.put(v, Double.POSITIVE_INFINITY);
        }
        dist.put(start, 0.0);

        while (true) {
            String u = null;
            double bestDist = Double.POSITIVE_INFINITY;
            for (String node : dist.keySet()) {
                if (!visited.contains(node) && dist.get(node) < bestDist) {
                    bestDist = dist.get(node);
                    u = node;
                }
            }
            if (u == null || u.equals(goal)) {
                break;
            }
            visited.add(u);

            List<Models.TransportEdge> edges = graph.get(u);
            if (edges != null) {
                for (Models.TransportEdge e : edges) {
                    double nd = dist.get(u) + e.costUsd;
                    double cur = dist.containsKey(e.destination) ? dist.get(e.destination) : Double.POSITIVE_INFINITY;
                    if (nd < cur) {
                        dist.put(e.destination, nd);
                        prev.put(e.destination, u);
                    }
                }
            }
        }

        List<String> path = new ArrayList<>();
        if (!dist.containsKey(goal) || dist.get(goal) == Double.POSITIVE_INFINITY) {
            return new PathResult(path, Double.POSITIVE_INFINITY);
        }
        for (String c = goal; c != null; c = prev.get(c)) {
            path.add(c);
        }
        Collections.reverse(path);
        return new PathResult(path, dist.get(goal));
    }

    public static List<Models.TripPackage> sortTripPackages(List<Models.TripPackage> list) {
        if (list.size() <= 1) {
            return new ArrayList<>(list);
        }
        int mid = list.size() / 2;
        List<Models.TripPackage> l = sortTripPackages(list.subList(0, mid));
        List<Models.TripPackage> r = sortTripPackages(list.subList(mid, list.size()));
        List<Models.TripPackage> res = new ArrayList<>(list.size());
        int i = 0, j = 0;
        while (i < l.size() && j < r.size()) {
            if (l.get(i).isCheaperOrEqual(r.get(j))) {
                res.add(l.get(i++));
            } else {
                res.add(r.get(j++));
            }
        }
        while (i < l.size()) res.add(l.get(i++));
        while (j < r.size()) res.add(r.get(j++));
        return res;
    }

    public static void sortFlightRoutes(Models.TransportEdge[] arr, int fst, int lst) {
        if (fst >= lst) return;
        double pivot = arr[fst].costUsd;
        int u = fst, d = lst;
        do {
            while (u < lst && arr[u].costUsd <= pivot) u++;
            while (arr[d].costUsd > pivot) d--;
            if (u < d) swap(arr, u, d);
        } while (u < d);
        swap(arr, fst, d);
        sortFlightRoutes(arr, fst, d - 1);
        sortFlightRoutes(arr, d + 1, lst);
    }

    private static void swap(Models.TransportEdge[] arr, int a, int b) {
        Models.TransportEdge t = arr[a];
        arr[a] = arr[b];
        arr[b] = t;
    }

    public static Models.AccommodationRate findRateByDate(
            List<Models.AccommodationRate> rates, int targetDay) {
        int lo = 0, hi = rates.size() - 1;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            int midDay = rates.get(mid).day;
            if (midDay == targetDay) return rates.get(mid);
            if (midDay < targetDay) lo = mid + 1;
            else hi = mid - 1;
        }
        return null;
    }

    public static class TripCatalog {
        private static class Node {
            Models.TripPackage data;
            Node left, right;
            Node(Models.TripPackage data) { this.data = data; }
        }

        private Node root;

        public void add(Models.TripPackage pkg) {
            root = insertRec(root, pkg);
        }

        private Node insertRec(Node cur, Models.TripPackage pkg) {
            if (cur == null) return new Node(pkg);
            if (pkg.isCheaperThan(cur.data)) cur.left = insertRec(cur.left, pkg);
            else cur.right = insertRec(cur.right, pkg);
            return cur;
        }

        public List<Models.TripPackage> getOrderedList() {
            List<Models.TripPackage> res = new ArrayList<>();
            collectRec(root, res);
            return res;
        }

        private void collectRec(Node n, List<Models.TripPackage> res) {
            if (n != null) {
                collectRec(n.left, res);
                res.add(n.data);
                collectRec(n.right, res);
            }
        }
    }

    public static List<String> buildOptimalCountryOrder(
            Map<String, List<Models.TransportEdge>> graph,
            Set<String> allCountries,
            String startCountry) {
        List<String> countryList = new ArrayList<>(allCountries);
        int n = countryList.size();
        Map<String, Integer> idxMap = new HashMap<>();
        for (int i = 0; i < n; i++) {
            idxMap.put(countryList.get(i), i);
        }

        double[][] costMatrix = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    costMatrix[i][j] = 0.0;
                } else {
                    costMatrix[i][j] = findCheapestFlight(graph, countryList.get(i), countryList.get(j)).totalCost;
                }
            }
        }

        int startIdx = idxMap.get(startCountry);
        boolean[] visited = new boolean[n];
        int[] order = new int[n];
        order[0] = startIdx;
        visited[startIdx] = true;

        for (int step = 1; step < n; step++) {
            int prevIdx = order[step - 1];
            int bestNext = -1;
            double bestCost = Double.POSITIVE_INFINITY;
            for (int cand = 0; cand < n; cand++) {
                if (!visited[cand] && costMatrix[prevIdx][cand] < bestCost) {
                    bestCost = costMatrix[prevIdx][cand];
                    bestNext = cand;
                }
            }
            order[step] = bestNext;
            visited[bestNext] = true;
        }

        boolean improved = true;
        while (improved) {
            improved = false;
            for (int i = 1; i < n - 1; i++) {
                for (int j = i + 1; j < n; j++) {
                    int[] candidate = Arrays.copyOf(order, n);
                    int left = i, right = j;
                    while (left < right) {
                        int tmp = candidate[left];
                        candidate[left] = candidate[right];
                        candidate[right] = tmp;
                        left++;
                        right--;
                    }
                    if (computeSequenceFlightCost(candidate, costMatrix) + 1e-9 < computeSequenceFlightCost(order, costMatrix)) {
                        order = candidate;
                        improved = true;
                    }
                }
            }
        }

        List<String> result = new ArrayList<>();
        for (int idx : order) {
            result.add(countryList.get(idx));
        }
        return result;
    }

    private static double computeSequenceFlightCost(int[] order, double[][] costMatrix) {
        double total = 0.0;
        for (int i = 0; i < order.length - 1; i++) {
            total += costMatrix[order[i]][order[i + 1]];
        }
        return total;
    }

    public static List<Models.TripPackage> evaluateAseanTourSchedules(
            Map<String, List<Models.TransportEdge>> graph,
            Map<String, List<Models.AccommodationRate>> ratesByCountry,
            List<Integer> days, List<String> seq, int nightsPerCountry) {
        double flightCost = 0;
        for (int i = 0; i < seq.size() - 1; i++) {
            flightCost += findCheapestFlight(graph, seq.get(i), seq.get(i + 1)).totalCost;
        }

        int totalNights = seq.size() * nightsPerCountry;
        String routeSummary = String.join(" -> ", seq);
        List<Models.TripPackage> list = new ArrayList<>();

        for (int startIdx = 0; startIdx <= days.size() - totalNights; startIdx++) {
            double hotelCost = 0;
            int idx = startIdx;
            for (String c : seq) {
                List<Models.AccommodationRate> rates = ratesByCountry.get(c);
                for (int n = 0; n < nightsPerCountry; n++) {
                    hotelCost += rates.get(idx++).finalRateUsd;
                }
            }
            list.add(new Models.TripPackage(days.get(startIdx), flightCost, hotelCost, routeSummary));
        }
        return list;
    }
}
