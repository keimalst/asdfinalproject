public class Models {
    public static class TransportEdge {
        public String origin;
        public String destination;
        public double costUsd;

        public TransportEdge(String origin, String destination, double costUsd) {
            this.origin = origin;
            this.destination = destination;
            this.costUsd = costUsd;
        }

        public String toString() {
            return origin + " -> " + destination + " ($" + (Math.round(costUsd * 100.0) / 100.0) + ")";
        }
    }

    public static class AccommodationRate {
        public int day;
        public String country;
        public double baseRateUsd;
        public int discountPct;
        public double finalRateUsd;

        public AccommodationRate(int day, String country, double baseRateUsd, int discountPct, double finalRateUsd) {
            this.day = day;
            this.country = country;
            this.baseRateUsd = baseRateUsd;
            this.discountPct = discountPct;
            this.finalRateUsd = finalRateUsd;
        }

        public String toString() {
            return "Tanggal " + day + " Des | " + country
                    + " | Base: $" + (Math.round(baseRateUsd * 100.0) / 100.0)
                    + " | Disc: " + discountPct + "%"
                    + " | Final: $" + (Math.round(finalRateUsd * 100.0) / 100.0);
        }
    }

    public static class TripPackage {
        public int startDay;
        public double totalFlightCost;
        public double totalHotelCost;
        public double grandTotalCost;
        public String routeSummary;

        public TripPackage(int startDay, double totalFlightCost, double totalHotelCost, String routeSummary) {
            this.startDay = startDay;
            this.totalFlightCost = totalFlightCost;
            this.totalHotelCost = totalHotelCost;
            this.grandTotalCost = totalFlightCost + totalHotelCost;
            this.routeSummary = routeSummary;
        }

        public boolean isCheaperThan(TripPackage other) {
            return this.grandTotalCost < other.grandTotalCost;
        }

        public boolean isCheaperOrEqual(TripPackage other) {
            return this.grandTotalCost <= other.grandTotalCost;
        }

        public String toString() {
            return "Start: " + startDay + " Des | Total: $" + (Math.round(grandTotalCost * 100.0) / 100.0)
                    + " (Flight: $" + (Math.round(totalFlightCost * 100.0) / 100.0)
                    + " + Hotel: $" + (Math.round(totalHotelCost * 100.0) / 100.0)
                    + ") | Rute: " + routeSummary;
        }
    }
}
