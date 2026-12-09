import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<String, List<Models.TransportEdge>> graph = new HashMap<>();
        List<Models.TransportEdge> allRoutes = new ArrayList<>();
        Map<String, List<Models.AccommodationRate>> hotelRatesByCountry = new HashMap<>();
        Set<String> countries = new TreeSet<>();
        List<Integer> days = new ArrayList<>();

        Scanner feeScanner = new Scanner(Main.class.getResourceAsStream("fee.txt"));
        if (feeScanner.hasNextLine()) feeScanner.nextLine();
        while (feeScanner.hasNext()) {
            String origin = feeScanner.next();
            String dest = feeScanner.next();
            double cost = Double.parseDouble(feeScanner.next());

            Models.TransportEdge edge = new Models.TransportEdge(origin, dest, cost);
            allRoutes.add(edge);
            countries.add(origin);
            countries.add(dest);
            if (!graph.containsKey(origin)) {
                graph.put(origin, new ArrayList<>());
            }
            graph.get(origin).add(edge);
        }
        feeScanner.close();

        Set<Integer> seenDays = new HashSet<>();
        Scanner accScanner = new Scanner(Main.class.getResourceAsStream("accomodation.txt"));
        if (accScanner.hasNextLine()) accScanner.nextLine();
        while (accScanner.hasNext()) {
            int day = Integer.parseInt(accScanner.next());
            String country = accScanner.next();
            double baseRate = Double.parseDouble(accScanner.next());
            int discountPct = Integer.parseInt(accScanner.next());
            double finalRate = Double.parseDouble(accScanner.next());

            Models.AccommodationRate rate = new Models.AccommodationRate(day, country, baseRate, discountPct, finalRate);
            if (!hotelRatesByCountry.containsKey(country)) {
                hotelRatesByCountry.put(country, new ArrayList<>());
            }
            hotelRatesByCountry.get(country).add(rate);
            if (seenDays.add(day)) {
                days.add(day);
            }
        }
        accScanner.close();

        System.out.println("====================================================================");
        System.out.println("                  ASEAN ROUTE & BUDGET OPTIMIZER");
        System.out.println("====================================================================");

        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("--------------------------- MENU PILIHAN ---------------------------");
            System.out.println("1. Optimasi Rute & Jadwal Perjalanan ASEAN (Semua / Custom)");
            System.out.println("2. Cari Rute Penerbangan Termurah Antar 2 Negara");
            System.out.println("3. Cari Tarif Hotel pada Tanggal Tertentu");
            System.out.println("4. Urutkan Daftar Rute Penerbangan Termurah");
            System.out.println("0. Keluar");
            System.out.print("Pilih menu [0-4]: ");

            String choice = sc.nextLine().trim();
            System.out.println();
            switch (choice) {
                case "1":
                    runTourOptimizer(sc, graph, hotelRatesByCountry, countries, days);
                    break;
                case "2":
                    runShortestFlight(sc, graph, countries);
                    break;
                case "3":
                    runHotelSearch(sc, hotelRatesByCountry, days);
                    break;
                case "4":
                    runSortRoutes(allRoutes);
                    break;
                case "0":
                    System.out.println("Program selesai. Terima kasih!");
                    sc.close();
                    return;
                default:
                    System.out.println("Pilihan tidak valid (0-4).");
            }
        }
    }

    private static void runTourOptimizer(Scanner sc,
                                         Map<String, List<Models.TransportEdge>> graph,
                                         Map<String, List<Models.AccommodationRate>> hotelRatesByCountry,
                                         Set<String> countries,
                                         List<Integer> days) {
        System.out.println("[1] OPTIMASI RUTE & JADWAL");
        System.out.println("Daftar Negara: " + countries);
        System.out.println("Mode Perjalanan:");
        System.out.println("  1. Semua Negara ASEAN (" + countries.size() + " Negara)");
        System.out.println("  2. Custom Negara Pilihan");
        System.out.print("Pilih mode [1-2]: ");
        String mode = sc.nextLine().trim();

        Set<String> targetCountries = new TreeSet<>();
        if (mode.equals("1")) {
            targetCountries.addAll(countries);
        } else if (mode.equals("2")) {
            System.out.println("Masukkan daftar negara yang ingin dikunjungi (pisahkan dengan koma)");
            System.out.println("Contoh: Indonesia, Singapore, Thailand, Malaysia");
            System.out.print("Negara tujuan: ");
            String[] tokens = sc.nextLine().split(",");
            for (String token : tokens) {
                String c = token.trim();
                if (c.isEmpty()) continue;
                if (!countries.contains(c)) {
                    System.out.println("Negara '" + c + "' tidak ditemukan dalam daftar.");
                    return;
                }
                targetCountries.add(c);
            }
            if (targetCountries.size() < 2) {
                System.out.println("Minimal pilih 2 negara berbeda untuk optimasi rute.");
                return;
            }
        } else {
            System.out.println("Pilihan mode tidak valid.");
            return;
        }

        System.out.println("Negara Terpilih (" + targetCountries.size() + "): " + targetCountries);
        System.out.print("Masukkan Negara Awal Keberangkatan: ");
        String startCountry = sc.nextLine().trim();

        if (!targetCountries.contains(startCountry)) {
            System.out.println("Negara awal harus termasuk dalam daftar negara yang dipilih.");
            return;
        }

        List<String> seq = Optimizer.buildOptimalCountryOrder(graph, targetCountries, startCountry);

        List<Models.TripPackage> candidates = Optimizer.evaluateAseanTourSchedules(graph, hotelRatesByCountry, days, seq, 2);
        List<Models.TripPackage> sorted = Optimizer.sortTripPackages(candidates);

        Optimizer.TripCatalog catalog = new Optimizer.TripCatalog();
        for (Models.TripPackage pkg : candidates) {
            catalog.add(pkg);
        }
        Models.TripPackage best = catalog.getOrderedList().get(0);

        System.out.println("\nRanking Tanggal Keberangkatan Terbaik (Top 10):");
        int displayLimit = Math.min(10, sorted.size());
        for (int i = 0; i < displayLimit; i++) {
            Models.TripPackage p = sorted.get(i);
            System.out.println("#" + (i + 1) + " | Start: " + p.startDay + " Des | Total: $"
                    + (Math.round(p.grandTotalCost * 100.0) / 100.0)
                    + " (Flight: $" + (Math.round(p.totalFlightCost * 100.0) / 100.0)
                    + " + Hotel: $" + (Math.round(p.totalHotelCost * 100.0) / 100.0) + ")");
        }
        System.out.println("\n REKOMENDASI TERBAIK: Tanggal Berangkat " + best.startDay
                + " Des | Rute: " + best.routeSummary
                + " | Total Biaya $" + (Math.round(best.grandTotalCost * 100.0) / 100.0));
        System.out.println();
    }

    private static void runShortestFlight(Scanner sc, Map<String, List<Models.TransportEdge>> graph, Set<String> countries) {
        System.out.println("[2] RUTE PENERBANGAN TERMURAH\nNegara: " + countries);
        System.out.print("Negara Asal   : ");
        String origin = sc.nextLine().trim();
        System.out.print("Negara Tujuan : ");
        String dest = sc.nextLine().trim();

        if (!countries.contains(origin) || !countries.contains(dest)) {
            System.out.println("Nama negara tidak ditemukan.");
            return;
        }
        Optimizer.PathResult res = Optimizer.findCheapestFlight(graph, origin, dest);
        if (res.path.isEmpty()) {
            System.out.println("Rute tidak tersedia.");
        } else {
            System.out.println("Rute Optimal: " + String.join(" -> ", res.path)
                    + " | Total Biaya: $" + (Math.round(res.totalCost * 100.0) / 100.0));
        }
    }

    private static void runHotelSearch(Scanner sc, Map<String, List<Models.AccommodationRate>> hotelRatesByCountry, List<Integer> days) {
        System.out.println("[3] PENCARIAN TARIF HOTEL HARIAN\nNegara: " + hotelRatesByCountry.keySet());
        System.out.print("Negara  : ");
        String country = sc.nextLine().trim();
        System.out.print("Tanggal Desember (1 - 30): ");
        int day = Integer.parseInt(sc.nextLine().trim());

        if (!hotelRatesByCountry.containsKey(country)) {
            System.out.println("Negara tidak ditemukan.");
            return;
        }
        Models.AccommodationRate found = Optimizer.findRateByDate(hotelRatesByCountry.get(country), day);
        if (found != null) {
            System.out.println("Data Ditemukan: " + found);
        } else {
            System.out.println("Tanggal di luar rentang (" + days.get(0) + " - " + days.get(days.size() - 1) + " Desember).");
        }
    }

    private static void runSortRoutes(List<Models.TransportEdge> allRoutes) {
        System.out.println("[4] TOP 10 RUTE PENERBANGAN TERMURAH");
        Models.TransportEdge[] arr = allRoutes.toArray(new Models.TransportEdge[0]);
        Optimizer.sortFlightRoutes(arr, 0, arr.length - 1);
        for (int i = 0; i < Math.min(10, arr.length); i++) {
            System.out.println("#" + (i + 1) + " | " + arr[i]);
        }
    }
}
