"""Throwaway fake of the Tin Ride API returning the sample data shown in docs/design/screens, so each screen can be
compared with its SVG in the same state. Login by phone: 803 123 4567 passenger, 805 987 6543 driver,
803 555 0142 park. A ride moves on by itself: SEARCHING (0-8 s) -> ACCEPTED (8-20 s) -> ARRIVED.
"""
import datetime
import json
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

NOW = lambda: int(time.time() * 1000)

USERS = {
    "8031234567": {"id": "u1", "name": "Ahmed Danladi", "role": "passenger", "state": "Plateau",
                   "localGovernment": "Jos North", "avatar": "bear", "rating": 4.8, "trips": 86},
    "8059876543": {"id": "u2", "name": "Ibrahim Abubakar", "role": "driver", "state": "Plateau",
                   "localGovernment": "Jos North", "rating": 4.9, "trips": 1240},
    "8035550142": {"id": "u3", "name": "Plateau Express Park", "role": "park", "state": "Plateau",
                   "localGovernment": "Jos North"},
    "8000000001": {"id": "u4", "name": "Tin HQ Dispatch", "role": "admin", "state": "Plateau", "localGovernment": "Jos North"},
}
CURRENT = {"user": USERS["8031234567"]}

PLACES = [
    {"id": "p1", "name": "Jos Main Market", "address": "Ahmadu Bello Way, Jos North"},
    {"id": "p2", "name": "University of Jos", "address": "Naraguta, Jos North"},
    {"id": "p3", "name": "Terminus Market", "address": "Jos North"},
    {"id": "p4", "name": "Jos Museum", "address": "Museum Road, Jos North"},
    {"id": "p5", "name": "Plateau Specialist Hospital", "address": "Jos North"},
    {"id": "p6", "name": "Katako Market", "address": "Jos North"},
    {"id": "p7", "name": "Bauchi Road, Jos North", "address": "Bauchi Road"},
]
SAVED = [
    {"label": "Home", "place": {"id": "s1", "name": "12 Bauchi Road, Jos North", "address": "12 Bauchi Road, Jos North"}},
    {"label": "Office", "place": {"id": "s2", "name": "University of Jos, Naraguta", "address": "University of Jos, Naraguta"}},
]
RIDES = {
    # The ride in progress on 18 Activity (arrived long ago, so it stays ARRIVED)
    "seed1": {"id": "seed1", "status": "ARRIVED", "pickup": {"name": "Bauchi Road"}, "dropoff": {"name": "Jos Main Market"},
              "vehicle": "KEKE", "goAndCome": False, "fare": 1432, "fareSoFar": 1432, "distanceKm": 5.2, "durationMin": 14,
              "pin": "4719", "waitingFeePerMin": 25, "driverVerified": False, "createdAt": time.time() - 3600},
}
DRIVER = {"id": "d1", "name": "Ibrahim Abubakar", "phoneNumber": "+2348031112222", "rating": 4.9, "trips": 1240,
          "ninVerified": True, "vehicleModel": "Toyota Corolla", "vehicleColor": "Silver", "plateNumber": "PLT 482 JS"}
STATE = {"online": True, "accepting": True, "request": True}


def fare(km, minutes, factor, go_and_come):
    f = max(600, 350 + 100 * km + 15 * minutes) * 1.3 * factor
    if go_and_come:
        f *= 2
    return int(round(f * 1.02))


def ride_view(ride):
    r = dict(ride)
    elapsed = time.time() - ride["createdAt"]
    if ride["status"] in ("SEARCHING", "ACCEPTED", "ARRIVED"):
        if elapsed < 8:
            r["status"] = "SEARCHING"
        elif elapsed < 20:
            r["status"] = "ACCEPTED"
            r["driverEtaMin"] = 3
        else:
            r["status"] = "ARRIVED"
            r["arrivedAt"] = int((ride["createdAt"] + 20) * 1000) - 161000
    if r["status"] != "SEARCHING":
        r["driver"] = DRIVER
    del r["createdAt"]
    return r


LAGOS = datetime.timezone(datetime.timedelta(hours=1))


def at(days_ago, hh, mm):
    d = datetime.datetime.now(LAGOS).replace(hour=hh, minute=mm, second=0, microsecond=0) - datetime.timedelta(days=days_ago)
    return int(d.timestamp() * 1000)


def activity(tab):
    if tab == "trips":
        return [
            {"id": "a1", "title": "Bauchi Road, Jos North → Jos Main Market", "at": at(0, 9, 12), "vehicle": "CAR", "distanceKm": 5.2, "amount": 1432, "status": "COMPLETED"},
            {"id": "a2", "title": "Terminus Market → University of Jos", "at": at(3, 17, 40), "vehicle": "KEKE", "distanceKm": 3.4, "amount": 850, "status": "COMPLETED"},
            {"id": "a3", "title": "Rayfield Resort → Jos Museum", "at": at(4, 13, 5), "vehicle": "MOTORCYCLE", "distanceKm": 2.8, "amount": 600, "status": "COMPLETED"},
            {"id": "a4", "title": "Plateau Specialist Hospital → Bauchi Road", "at": at(6, 8, 30), "vehicle": "CAR", "distanceKm": 9.1, "amount": 2150, "status": "COMPLETED"},
            {"id": "a5", "title": "Laranto Roundabout → Yakubu Gowon Way", "at": at(8, 6, 15), "vehicle": "CAR", "status": "CANCELLED"},
            {"id": "a6", "title": "Angwan Rogo → Katako Market", "at": at(10, 16, 20), "vehicle": "KEKE", "distanceKm": 2.9, "amount": 700, "status": "COMPLETED"},
        ]
    return []


# Travel by park (designs 07-10)
TRAVEL_ROUTES = [
    {"from": "Jos", "to": "Abuja", "distanceKm": 230, "duration": "~4.5 h", "parks": 5, "fromPrice": 10500},
    {"from": "Jos", "to": "Kaduna", "distanceKm": 250, "duration": "~4.5 h", "parks": 4, "fromPrice": 8500},
    {"from": "Jos", "to": "Kano", "distanceKm": 360, "duration": "~6 h", "parks": 2, "fromPrice": 10500},
    {"from": "Jos", "to": "Bauchi", "distanceKm": 150, "duration": "~2.5 h", "parks": 3, "fromPrice": 5500},
    {"from": "Jos", "to": "Gombe", "distanceKm": 290, "duration": "~4.5 h", "parks": 2, "fromPrice": 8500},
    {"from": "Jos", "to": "Makurdi", "distanceKm": 290, "duration": "~5 h", "parks": 1, "fromPrice": 8000},
]
PARK = {
    "id": "pe", "name": "Plateau Express Park", "address": "Terminus Road, Jos North", "phone": "0803 555 0142",
    "badge": "Gold verified", "rating": 4.8, "onTimePercent": 97, "trips": 2140, "yearsOnTinRide": 12,
    "amenities": ["Air conditioning", "Free WiFi", "Phone charging", "Luggage space", "Luxury 18-seater"],
    "reviews": [
        {"name": "Musa Ibrahim", "stars": 5, "text": "Left on time, clean bus and the driver was calm. Will use again."},
        {"name": "Blessing Okoro", "stars": 5, "text": "Easy to find the park. Staff were helpful with my luggage."},
        {"name": "Hauwa Sani", "stars": 4, "text": "Good trip. Wish the AC was a bit stronger."},
    ],
    "goodToKnow": [
        "Arrive 30 minutes before departure with your booking code.",
        "Your seats are held for you until 1 hour before departure.",
        "Pay the park directly (cash or transfer). Tin Ride never takes your money.",
        "Free cancellation up to 3 hours before departure.",
    ],
}
OTHER_PARKS = [
    {"id": "ns", "name": "NorthStar Motors", "address": "Bauchi Road, Jos", "phone": "0803 555 0199", "badge": "Verified", "rating": 4.6},
    {"id": "gm", "name": "Gold Mark Transport", "address": "Rukuba Road, Jos", "rating": 4.4},
]
DEPARTURES = [
    {"id": "d1", "time": "6:30 AM", "seats": 18, "taken": [2, 3, 4, 5, 16], "price": 11500, "frontRowExtra": 1000},
    {"id": "d2", "time": "8:00 AM", "seats": 18, "taken": [1, 3, 4, 9, 10], "price": 11500, "frontRowExtra": 1000},
    {"id": "d3", "time": "10:30 AM", "seats": 18, "taken": [1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 13], "price": 11500, "frontRowExtra": 1000},
    {"id": "d4", "time": "2:00 PM", "seats": 18, "taken": [3, 4, 5, 6, 7, 8, 9, 10, 14, 15], "price": 11500, "frontRowExtra": 1000},
]
BOOKINGS = [
    {"id": "b0", "code": "TR-7Q2LM4", "park": OTHER_PARKS[0], "from": "Jos", "to": "Kaduna", "departs": "Today · 7:00 AM",
     "seats": [4], "total": 8500, "status": "LIVE", "vehicle": "Coaster 22-seater",
     "live": {"progress": 0.62, "arrivesInMin": 103, "coveredKm": 155, "shareUrl": "https://tinride.app/t/7Q2LM4"}},
    {"id": "b1", "code": "TR-48K2P9", "park": PARK, "from": "Jos", "to": "Abuja", "departs": "Thu 3 Dec · 8:00 AM",
     "seats": [7, 8], "total": 23000, "status": "CONFIRMED"},
]


# Aika errands (designs 23-25)
AIKAS = [
    {"id": "k1", "name": "Ibrahim Yakubu", "age": 34, "rating": 4.9, "jobs": 412, "years": 3, "aikaId": "TR-AK-207",
     "skills": ["BUY_FOR_ME", "DELIVERY", "INSPECTION"], "languages": ["Hausa", "English"], "available": True, "etaMin": 6},
    {"id": "k2", "name": "Rifkatu Joseph", "age": 28, "rating": 4.9, "jobs": 268, "years": 2, "aikaId": "TR-AK-118",
     "skills": ["HOME_SERVICE", "BUY_FOR_ME", "DELIVERY"], "languages": ["English"], "available": True, "etaMin": 9},
    {"id": "k3", "name": "Musa Garba", "age": 29, "rating": 4.8, "jobs": 331, "years": 2, "aikaId": "TR-AK-164",
     "skills": ["INSPECTION", "DELIVERY"], "languages": ["Hausa"], "available": True, "etaMin": 12},
    {"id": "k4", "name": "Peter Gyang", "age": 38, "rating": 4.8, "jobs": 305, "years": 3, "aikaId": "TR-AK-090",
     "skills": ["HOME_SERVICE", "INSPECTION", "BUY_FOR_ME"], "languages": ["English"], "available": True, "etaMin": 8},
    {"id": "k5", "name": "Danjuma Pam", "age": 41, "rating": 4.7, "jobs": 529, "years": 4, "aikaId": "TR-AK-031",
     "skills": ["BUY_FOR_ME", "DELIVERY"], "languages": ["Hausa", "English"], "available": False, "backInMin": 40},
    {"id": "k6", "name": "Sani Abdullahi", "age": 27, "rating": 4.6, "jobs": 142, "years": 1, "aikaId": "TR-AK-233",
     "skills": ["DELIVERY", "BUY_FOR_ME"], "languages": ["Hausa"], "available": False, "backInMin": 25},
]
ERRANDS = {}
ERRAND_STEPS = ["REQUESTED", "ON_THE_WAY", "ARRIVED", "IN_PROGRESS", "COMPLETED"]


def errand_estimate(b):
    size = b.get("size", "MEDIUM")
    base = {"SMALL": 500, "MEDIUM": 800, "LARGE": 1300}[size]
    km = 3 if b.get("deliverTo") else None
    kg = b.get("weightKg", 8)
    lines = [{"label": size.capitalize() + " errand base", "amount": base}]
    if km:
        lines.append({"label": "Distance %d km × ₦120" % km, "amount": km * 120})
    lines.append({"label": "Weight %d kg (15 kg included)" % kg, "amount": max(0, kg - 15) * 50})
    if b.get("need", "BUY_FOR_ME") == "BUY_FOR_ME":
        lines.append({"label": "Buy for me service fee", "amount": 200})
    if b.get("urgent"):
        lines.append({"label": "Urgent", "amount": 300})
    sub = sum(l["amount"] for l in lines)
    fee = round(sub * 0.02)
    lines.append({"label": "Booking fee 2%", "amount": fee})
    total = -(-(sub + fee) // 10) * 10
    return {"lines": lines, "total": total, "distanceKm": km, "includedKg": 15, "maxKg": 30}


def errand_now(e):
    step = min(int((time.time() - e["createdAt"]) // 10), len(ERRAND_STEPS) - 1)
    out = {k: v for k, v in e.items() if k != "createdAt"}
    out["status"] = ERRAND_STEPS[step]
    return out


# Ride chat, help and complaints (designs 28, 30, 31)
CHATS = {}


def chat_for(ride_id):
    if ride_id not in CHATS:
        CHATS[ride_id] = [
            {"id": "m1", "mine": False, "kind": "TEXT", "text": "Good morning Ahmed, I have accepted your ride. I'm 3 minutes away.", "at": at(0, 7, 42)},
            {"id": "m2", "mine": True, "kind": "TEXT", "text": "Okay, I'm at the blue gate near the pharmacy.", "at": at(0, 7, 43)},
            {"id": "m3", "mine": True, "kind": "LOCATION", "text": "", "minutes": 30, "at": at(0, 7, 43)},
            {"id": "m4", "mine": False, "kind": "TEXT", "text": "I can see you. Grey Corolla, I'm flashing my lights.", "at": at(0, 7, 45)},
            {"id": "m5", "mine": True, "kind": "TEXT", "text": "Coming now.", "at": at(0, 7, 45)},
        ]
    return {"with": {"name": "Ibrahim Abubakar", "role": "Your driver", "detail": "Corolla PLT 482 JS", "phone": "08035550101"},
            "messages": CHATS[ride_id], "open": True}


FAQ = [
    {"question": "How do I pay for a ride?", "answer": "You pay your driver in cash at the end of the ride. The price is fixed before you book."},
    {"question": "What is the waiting fee?", "answer": "After the driver arrives you have 3 free minutes. Then it's ₦25 a minute, shown on your trip."},
    {"question": "How do I schedule or cancel a ride?", "answer": "Tap Schedule on Home to book for later. To cancel, open the trip and tap Cancel ride."},
    {"question": "How does Aika errand work?", "answer": "Tell us what you need, pick an approved Aika, and pay them in cash when it's done."},
    {"question": "Driver: what is the 13% commission?", "answer": "Tin Ride keeps 13% of each fare. You pay it weekly from the Commission screen."},
]


# Driver work screens (designs 33, 36-40)
def driver_trips(f):
    items = [
        {"id": "d1", "title": "Bauchi Road → Jos Main Market", "at": at(0, 9, 12), "vehicle": "KEKE", "distanceKm": 5.2, "amount": 1432, "status": "COMPLETED", "person": "Ahmed D."},
        {"id": "d2", "title": "Terminus Market → University of Jos", "at": at(0, 8, 5), "vehicle": "KEKE", "distanceKm": 3.4, "amount": 850, "status": "COMPLETED", "person": "Grace B."},
        {"id": "d3", "title": "Angwan Rogo → Katako Market", "at": at(3, 17, 40), "vehicle": "KEKE", "distanceKm": 2.9, "amount": 700, "status": "COMPLETED", "person": "Musa T."},
        {"id": "d4", "title": "Rayfield Resort → Jos Museum", "at": at(3, 13, 5), "vehicle": "KEKE", "distanceKm": 2.8, "status": "CANCELLED", "person": "Hannah P."},
        {"id": "d5", "title": "Laranto Roundabout → Yakubu Gowon Way", "at": at(4, 16, 30), "vehicle": "KEKE", "distanceKm": 6.1, "amount": 1650, "status": "COMPLETED", "person": "Samuel K."},
        {"id": "d6", "title": "Bukuru Market → Jos Main Market", "at": at(5, 10, 15), "vehicle": "KEKE", "distanceKm": 8.4, "amount": 2100, "status": "COMPLETED", "person": "Ruth D."},
        {"id": "d7", "title": "Plateau Specialist Hospital → Rukuba Road", "at": at(6, 15, 20), "vehicle": "KEKE", "distanceKm": 4, "status": "CANCELLED", "person": "Yusuf A."},
    ]
    if f == "completed":
        items = [i for i in items if i["status"] == "COMPLETED"]
    elif f == "cancelled":
        items = [i for i in items if i["status"] == "CANCELLED"]
    return {"weekKept": 5857, "weekTrips": 5, "weekDistanceKm": 26.0, "rating": 4.9, "items": items}


def driver_earnings(period):
    if period == "week":
        days = [{"label": d, "kept": k, "today": d == "Sat"} for d, k in
                [("Mon", 13800), ("Tue", 16200), ("Wed", 10800), ("Thu", 15400), ("Fri", 19600), ("Sat", 20500), ("Sun", 9800)]]
        return {"label": "Mon to Sat, 9 to 14 Nov", "kept": 96300, "faresCollected": 110690, "commission": 14390, "jobs": 64,
                "days": days, "commissionOwed": 3200, "commissionLimit": 5000}
    if period == "today":
        return {"label": "Today", "kept": 16008, "faresCollected": 18400, "commission": 2392, "jobs": 12, "commissionOwed": 3200, "commissionLimit": 5000}
    return {"label": "November", "kept": 341200, "faresCollected": 392180, "commission": 50980, "jobs": 231, "commissionOwed": 3200, "commissionLimit": 5000}


COMMISSION = {"owed": 3200, "limit": 5000, "receiptPending": False, "bankName": "[BANK NAME]", "accountNumber": "[ACCOUNT NUMBER]",
              "recent": [{"title": "Main Market ride", "fare": 1432, "commission": 186}, {"title": "Terminus to Rayfield", "fare": 880, "commission": 114},
                         {"title": "Aika errand", "fare": 928, "commission": 121}, {"title": "Go & Come", "fare": 2860, "commission": 372}]}
SERVICES = {"rides": True, "errands": True, "deliveries": True, "goAndCome": True, "scheduled": False}
ZONES = [
    {"name": "Terminus Market", "short": "Terminus", "level": "VERY_BUSY", "multiplier": 1.6, "minutesAway": 6, "x": 0.343, "y": 0.42, "heat": 1.0},
    {"name": "Jos Main Market", "short": "Jos", "level": "VERY_BUSY", "multiplier": 1.5, "minutesAway": 9, "x": 0.7, "y": 0.6, "heat": 0.74},
    {"name": "University of Jos", "short": "University", "level": "BUSY", "multiplier": 1.4, "minutesAway": 12, "x": 0.829, "y": 0.24, "heat": 0.545},
    {"name": "Rayfield", "level": "BUSY", "multiplier": 1.3, "minutesAway": 15, "x": 0.186, "y": 0.74, "heat": 0.285},
    {"name": "Bukuru", "level": "QUIET", "multiplier": 1.2, "minutesAway": 20, "x": 0.543, "y": 0.872, "heat": 0.09},
]
DTRIP = {"trip": None}
ONBOARD = {"approved": False, "step": 3,
           "appointment": {"at": "Mon 16 Nov · 10:00 AM", "address": "[TIN RIDE OFFICE ADDRESS], Jos"},
           "documents": [{"name": "Driver's licence", "note": "Valid"}, {"name": "Vehicle registration papers", "note": "Valid"},
                         {"name": "Road worthiness certificate", "note": "Valid"}, {"name": "Vehicle insurance", "note": "Valid"},
                         {"name": "NIN slip or card", "note": "Valid"}, {"name": "2 passport photographs", "note": "Recent"}]}


def new_driver_trip():
    return {"id": "t1", "status": "TO_PICKUP", "passenger": {"name": "Ahmed Danladi", "rating": 4.8, "trips": 86, "phone": "08031234567"},
            "pickup": {"name": "Bauchi Road, Jos North"}, "dropoff": {"name": "Jos Main Market"}, "fare": 1432, "etaMin": 3, "distanceKm": 1.1,
            "instruction": {"distanceM": 250, "text": "Turn right onto Bauchi Road", "turn": "RIGHT"}}


# Park tabs (designs 13-15)
PARK_DEPARTURES = [
    {"id": "p1", "time": "6:30", "period": "AM", "route": "Jos → Abuja", "plate": "JOS-482-XA", "driver": "Danladi Pam", "status": "DEPARTED", "seatsBooked": 11, "seats": 18, "expected": 126500, "boarded": 0},
    {"id": "p2", "time": "8:00", "period": "AM", "route": "Jos → Abuja", "plate": "JOS-118-KD", "driver": "Yakubu Dung", "status": "BOARDING", "seatsBooked": 7, "seats": 18, "expected": 80500, "boarded": 0},
    {"id": "p3", "time": "10:30", "period": "AM", "route": "Jos → Kaduna", "plate": "JOS-907-PL", "driver": "Sani Garba", "status": "SCHEDULED", "seatsBooked": 15, "seats": 18, "expected": 135000, "boarded": 0},
    {"id": "p4", "time": "2:00", "period": "PM", "route": "Jos → Kano", "plate": "ABJ-330-TY", "driver": "Peter Gyang", "status": "SCHEDULED", "seatsBooked": 10, "seats": 14, "expected": 105000, "boarded": 0},
    {"id": "p5", "time": "4:30", "period": "PM", "route": "Jos → Bauchi", "plate": "JOS-554-BC", "driver": "Musa Tanko", "status": "SCHEDULED", "seatsBooked": 3, "seats": 6, "expected": 18000, "boarded": 0},
]
PARK_DEMAND = {
    "route": "Jos → Abuja", "growthPercent": 34,
    "days": [{"label": d, "searches": n} for d, n in [("Mon", 22), ("Tue", 25), ("Wed", 28), ("Thu", 34), ("Fri", 47), ("Sat", 39), ("Sun", 31)]],
    "missing": [
        {"id": "m1", "title": "Jos → Abuja · Fri", "detail": "47 searches · 6 seats left", "potential": 188000, "action": "ADD_BUS", "actionLabel": "Add a bus"},
        {"id": "m2", "title": "Jos → Kano · Sat", "detail": "29 searches · 9 seats left", "potential": 94500, "action": "ADD_TRIP", "actionLabel": "Add 6:00 AM trip"},
        {"id": "m3", "title": "Jos → Lagos · Mon", "detail": "18 searches · no departure yet", "potential": 342000, "action": "NEW_ROUTE", "actionLabel": "Open a new route"},
    ],
    "pricing": {"day": "Friday", "route": "Jos → Abuja", "suggested": 12500, "min": 9500, "max": 16000, "expectedFullPercent": 82, "revenue": 369000,
                "revenueNote": "2 buses", "why": "Friday searches are up 34% and 2 competitors are already above ₦12,000."},
    "compare": {"cheapest": 10500, "average": 12000, "yours": 11500, "highest": 14500, "rankTitle": "#1 rated",
                "rankDetail": "2nd cheapest of 5 parks · 62% of searches open your page"},
    "alert": {"title": "Christmas travel · 18–24 Dec", "detail": "Expect about 60% more searches. Parks that open early sell out first.", "action": "Open December sales early"},
}
PARK_ROUTES = [
    {"id": "r1", "name": "Jos → Abuja", "distanceKm": 230, "duration": "~4.5 h", "active": True, "fare": 11500, "times": ["6:30 AM", "8:00 AM", "10:30 AM", "2:00 PM"]},
    {"id": "r2", "name": "Jos → Kaduna", "distanceKm": 250, "duration": "~4.5 h", "active": True, "fare": 9000, "times": ["6:30 AM", "8:00 AM", "10:30 AM", "2:00 PM"]},
    {"id": "r3", "name": "Jos → Kano", "distanceKm": 360, "duration": "~6 h", "active": True, "fare": 10500, "times": ["6:30 AM", "8:00 AM"]},
    {"id": "r4", "name": "Jos → Bauchi", "distanceKm": 150, "duration": "~2.5 h", "active": True, "fare": 6000, "times": ["6:30 AM", "8:00 AM"]},
    {"id": "r5", "name": "Jos → Gombe", "distanceKm": 290, "duration": "~4.5 h", "active": True, "fare": 9500, "times": ["6:30 AM", "8:00 AM"]},
    {"id": "r6", "name": "Jos → Lagos", "distanceKm": 900, "duration": "~14 h", "active": True, "fare": 38000, "times": ["6:30 AM", "8:00 AM"]},
]


# Admin dispatch (design 41)
ADMIN_ERRANDS = [
    {"id": "x1", "code": "#AK-2099", "at": at(0, 10, 48), "status": "REQUESTED", "passengerName": "Amina Yusuf", "passengerPhone": "0802 555 0198",
     "payment": "Cash on completion", "title": "House cleaning", "distanceKm": 7, "total": 2180,
     "request": {"need": "HOME_SERVICE", "size": "MEDIUM", "weightKg": 10, "note": "Please clean the living room and kitchen, and take the bags to the gate.",
                 "deliverTo": {"name": "21 Zaria Road, Jos North"}},
     "aika": {"id": "k4", "name": "Peter Gyang", "available": True, "rating": 4.8, "aikaId": "TR-AK-090"}},
    {"id": "x2", "code": "#AK-2097", "at": at(0, 9, 55), "status": "IN_PROGRESS", "passengerName": "Ahmed Danladi", "passengerPhone": "0803 123 4567",
     "payment": "Cash on completion", "title": "Market shopping", "distanceKm": 5, "total": 1630,
     "request": {"need": "BUY_FOR_ME", "size": "MEDIUM", "weightKg": 9, "deliverTo": {"name": "12 Bauchi Road, Jos North"}},
     "aika": {"id": "k1", "name": "Ibrahim Yakubu", "available": False, "rating": 4.9, "aikaId": "TR-AK-207"}},
]


def day_label(iso):
    d = datetime.date.fromisoformat(iso) if iso else datetime.datetime.now(LAGOS).date()
    return d.strftime("%a ") + str(d.day) + d.strftime(" %b")


def dashboard():
    return {
        "park": {"name": "Plateau Express Park", "address": "Terminus Road, Jos North", "since": 2014, "badge": "Gold verified"},
        "acceptingBookings": STATE["accepting"], "unreadNotifications": 1,
        "bookingsToday": 19, "bookingsThisHour": 4, "seatsFilledPercent": 74, "seatsTotal": 94,
        "toCollect": 237500, "boarded": 31, "boardingTotal": 69, "departuresLeft": 2,
        "nextDeparture": {"route": "Jos → Abuja", "time": "8:00 AM", "vehicle": "Luxury 18-seater", "bay": "Bay 2",
                          "plate": "JOS-482-XA", "leavesAt": NOW() + (46 * 60 + 58) * 1000, "seatsBooked": 15,
                          "seats": 18, "waitlist": 3},
        "demand": {"searches": 47, "route": "Jos → Abuja", "day": "Friday", "seatsLeft": 6, "potential": 188000},
        "liveBookings": [
            {"passengerName": "Ahmed Danladi", "seats": 2, "trip": "Jos → Abuja · Thu 3 Dec 8:00 AM", "bookedAt": NOW()},
            {"passengerName": "Musa Ibrahim", "seats": 2, "trip": "Jos → Abuja · Today 8:00 AM", "bookedAt": NOW() - 120000},
            {"passengerName": "Hauwa Sani", "seats": 1, "trip": "Jos → Kaduna · Today 10:30 AM", "bookedAt": NOW() - 300000},
            {"passengerName": "Chinedu Eze", "seats": 3, "trip": "Jos → Abuja · Today 2:00 PM", "bookedAt": NOW() - 480000},
        ],
        "alert": {"title": "Union licence expires in 12 days", "detail": "Renew to keep your Gold badge"},
    }


def account():
    return {
        "park": {"name": "Plateau Express Park", "address": "Terminus Road, Jos North", "since": 2014, "badge": "Gold verified"},
        "verification": {"title": "Gold verified", "detail": "Top placement in passenger search", "level": 3, "levels": 3,
                         "checks": ["On-site visit", "50+ trips", "4.5★ rating"]},
        "plaque": {"installedOn": "12 Oct 2026", "qr": "TINRIDE-PARK-PE-0142"},
        "ledger": {"ticketsSold": 412, "collected": 4856000, "cash": 3112000, "transfer": 1744000},
        "team": [{"name": "Danladi Pam", "role": "Dispatcher", "active": True},
                 {"name": "Ruth Dakup", "role": "Ticket officer", "active": True},
                 {"name": "Samuel Gyang", "role": "Manager", "active": True}],
        "plan": {"name": "Launch period — free", "detail": "No fees until 17 Feb 2027", "active": True},
    }


class Handler(BaseHTTPRequestHandler):
    def reply(self, data, status=200, message="OK"):
        body = json.dumps({"status": status, "message": message, "data": data}).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def body(self):
        n = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(n) if n else b""
        if "multipart" in (self.headers.get("Content-Type") or ""):
            return {"_multipart": len(raw)}
        return json.loads(raw or b"{}") if raw else {}

    def do_GET(self):
        url = urlparse(self.path)
        p = url.path
        if p.startswith("/rides/") and p.endswith("/chat"):
            return self.reply(chat_for(p.split("/")[2]))
        if p == "/app/version":
            return self.reply({"minBuild": 0, "latestBuild": 0, "storeUrl": "", "message": None})
        if p == "/places/saved":
            return self.reply(SAVED)
        if p == "/places/recent":
            return self.reply(PLACES[:6])
        if p == "/places/search":
            q = parse_qs(url.query).get("q", [""])[0].lower()
            return self.reply([x for x in PLACES if q in x["name"].lower() or q in (x["address"] or "").lower()])
        if p == "/rides/active":
            for ride in RIDES.values():
                v = ride_view(ride)
                if v["status"] in ("SEARCHING", "ACCEPTED", "ARRIVED", "IN_PROGRESS"):
                    return self.reply(v)
            return self.reply(None)
        if p.startswith("/rides/"):
            ride = RIDES.get(p.split("/")[2])
            return self.reply(ride_view(ride)) if ride else self.reply(None, 404, "We couldn't find that ride.")
        if p == "/driver/summary":
            return self.reply({"online": STATE["online"], "todayEarnings": 18400, "todayTrips": 12, "onlineMinutes": 320,
                               "commissionOwed": 3200, "commissionLimit": 5000})
        if p == "/driver/requests/next":
            if not (STATE["online"] and STATE["request"]):
                return self.reply(None)
            return self.reply({"id": "rq1", "pickup": {"name": "Bauchi Road, Jos North"}, "pickupDistanceKm": 1.1,
                               "pickupEtaMin": 3, "dropoff": {"name": "Jos Main Market"}, "tripDistanceKm": 5.2,
                               "tripDurationMin": 14, "fare": 1432, "commission": 186, "driverKeeps": 1246,
                               "expiresInSec": 18})
        if p == "/admin/overview":
            return self.reply({"ridesToday": 412, "activeDrivers": 86, "errandsToday": 37, "parkBookingsToday": 129, "openComplaints": 4, "flaggedDrivers": 2})
        if p == "/admin/dispatch/summary":
            return self.reply({"waiting": sum(e["status"] == "REQUESTED" for e in ADMIN_ERRANDS),
                               "onJobs": sum(e["status"] not in ("REQUESTED", "DECLINED", "COMPLETED") for e in ADMIN_ERRANDS),
                               "aikasFree": sum(a["available"] for a in AIKAS)})
        if p == "/admin/errands":
            tab = parse_qs(url.query).get("tab", ["requests"])[0]
            want = (lambda e: e["status"] == "REQUESTED") if tab == "requests" else (lambda e: e["status"] not in ("REQUESTED", "DECLINED", "COMPLETED"))
            return self.reply([e for e in ADMIN_ERRANDS if want(e)])
        if p == "/admin/aikas":
            return self.reply(AIKAS)
        if p == "/park/departures":
            return self.reply(PARK_DEPARTURES)
        if p == "/park/demand":
            return self.reply(PARK_DEMAND)
        if p == "/park/routes":
            return self.reply(PARK_ROUTES)
        if p == "/driver/trips":
            return self.reply(driver_trips(parse_qs(url.query).get("filter", ["all"])[0]))
        if p == "/driver/earnings":
            return self.reply(driver_earnings(parse_qs(url.query).get("period", ["week"])[0]))
        if p == "/driver/commission":
            return self.reply(COMMISSION)
        if p == "/driver/id-card":
            return self.reply({"name": "Ibrahim Yakubu", "idNumber": "TR-JOS-20481", "vehicle": "Keke Napep", "vehicleType": "KEKE",
                               "plate": "482 JS", "validUntil": "Dec 2026", "approved": True, "qr": "TR-JOS-20481"})
        if p == "/driver/tools":
            return self.reply({"zones": ZONES, "services": SERVICES})
        if p == "/driver/trip":
            return self.reply(DTRIP["trip"])
        if p == "/driver/onboarding":
            return self.reply(ONBOARD)
        if p == "/activity":
            return self.reply(activity(parse_qs(url.query).get("tab", ["trips"])[0]))
        if p == "/support/faq":
            return self.reply(FAQ)
        if p == "/errands/aikas":
            f = parse_qs(url.query).get("filter", ["all"])[0]
            out = AIKAS
            if f == "available":
                out = [a for a in AIKAS if a["available"]]
            elif f == "top":
                out = sorted(AIKAS, key=lambda a: -a["rating"])
            elif f == "hausa":
                out = [a for a in AIKAS if "Hausa" in a["languages"]]
            return self.reply(out)
        if p.startswith("/errands/") and p.count("/") == 2:
            e = ERRANDS.get(p.split("/")[2])
            return self.reply(errand_now(e)) if e else self.reply(None, 404, "Errand not found")
        if p == "/travel/routes":
            return self.reply(TRAVEL_ROUTES)
        if p == "/travel/parks":
            return self.reply([
                {"park": PARK, "price": 11500, "nextDeparture": "6:30 AM", "seatsLeft": 13},
                {"park": OTHER_PARKS[0], "price": 10500, "nextDeparture": "7:00 AM", "seatsLeft": 9},
                {"park": OTHER_PARKS[1], "price": 10500, "nextDeparture": "9:00 AM", "seatsLeft": 4},
            ])
        if p.startswith("/travel/parks/"):
            q = parse_qs(url.query)
            park = PARK if p.endswith("/pe") else next((x for x in OTHER_PARKS if p.endswith("/" + x["id"])), PARK)
            return self.reply({"park": park, "from": q.get("from", ["Jos"])[0], "to": q.get("to", ["Abuja"])[0],
                               "day": day_label(q.get("date", [None])[0]), "duration": "~4.5 h", "distanceKm": 230, "departures": DEPARTURES})
        if p == "/travel/bookings":
            return self.reply(BOOKINGS)
        if p == "/park/dashboard":
            return self.reply(dashboard())
        if p == "/park/account":
            return self.reply(account())
        self.reply(None, 404, "Not found")

    def do_PUT(self):
        p = urlparse(self.path).path
        b = self.body()
        if p.startswith("/park/routes/"):
            rid = p.rsplit("/", 1)[1]
            for i, x in enumerate(PARK_ROUTES):
                if x["id"] == rid:
                    PARK_ROUTES[i] = dict(x, **{k: b[k] for k in ("active", "fare", "times") if k in b})
                    return self.reply(PARK_ROUTES[i])
            return self.reply(None, 404, "Route not found")
        if p.startswith("/admin/aikas/"):
            a = next((x for x in AIKAS if x["id"] == p.rsplit("/", 1)[1]), None)
            if not a:
                return self.reply(None, 404, "Aika not found")
            a["available"] = bool(b.get("available"))
            return self.reply(a)
        if p == "/driver/services":
            SERVICES.update(b)
            return self.reply(SERVICES)
        if p == "/users/me":
            CURRENT["user"] = dict(CURRENT["user"], name=b.get("name"), avatar=b.get("avatar"))
            return self.reply(CURRENT["user"])
        self.reply(None, 404, "Not found")

    def do_POST(self):
        p = urlparse(self.path).path
        b = self.body()
        if p == "/auth/login":
            return self.reply({"resentCount": 60000})
        if p == "/auth/validate-otp":
            digits = "".join(c for c in b.get("phoneNumber", "") if c.isdigit())[-10:]
            user = dict(USERS.get(digits, USERS["8031234567"]), phoneNumber="+234" + digits)
            CURRENT["user"] = user
            return self.reply({"token": "t", "refreshToken": "r", "user": user})
        if p in ("/auth/logout", "/auth/refresh"):
            return self.reply({"token": "t"})
        if p == "/rides/estimate":
            km, minutes = 5.2, 14
            g = b.get("goAndCome", False)
            return self.reply({"distanceKm": km, "durationMin": minutes, "highDemand": False, "options": [
                {"vehicle": "CAR", "fare": fare(km, minutes, 1.0, g), "pickupEtaMin": 3},
                {"vehicle": "KEKE", "fare": fare(km, minutes, 0.7, g), "pickupEtaMin": 2},
                {"vehicle": "MOTORCYCLE", "fare": fare(km, minutes, 0.55, g), "pickupEtaMin": 1},
            ]})
        if p == "/rides":
            rid = uuid.uuid4().hex[:8]
            RIDES[rid] = {"id": rid, "status": "SEARCHING", "pickup": b["pickup"], "dropoff": b["dropoff"],
                          "vehicle": b["vehicle"], "goAndCome": b.get("goAndCome", False), "fare": b["quotedFare"],
                          "fareSoFar": b["quotedFare"], "distanceKm": 5.2, "durationMin": 14, "pin": "4719",
                          "waitingFeePerMin": 25, "driverVerified": False, "createdAt": time.time()}
            return self.reply(ride_view(RIDES[rid]))
        if p.endswith("/cancel"):
            ride = RIDES[p.split("/")[2]]
            ride["status"] = "CANCELLED"
            return self.reply(ride_view(ride))
        if p.endswith("/verify-driver"):
            ride = RIDES[p.split("/")[2]]
            ok = b.get("code") == "TR-JOS-20481"
            if ok:
                ride["status"] = "IN_PROGRESS"
                ride["driverVerified"] = True
            return self.reply({"valid": ok})
        if p.startswith("/rides/") and p.endswith("/chat"):
            rid = p.split("/")[2]
            chat_for(rid)
            CHATS[rid].append({"id": uuid.uuid4().hex[:8], "mine": True, "kind": b.get("kind", "TEXT"), "text": b.get("text") or "",
                               "minutes": b.get("minutes"), "at": int(time.time() * 1000)})
            return self.reply(chat_for(rid))
        if p == "/support/assistant":
            q = (b.get("message") or "").lower()
            ans = next((f["answer"] for f in FAQ if any(w in q for w in f["question"].lower().split() if len(w) > 4)),
                       "I couldn't find that. Tap the ? button to write to Tin HQ and a person will reply.")
            return self.reply({"reply": ans})
        if p == "/support/complaints":
            return self.reply({"id": uuid.uuid4().hex[:8], "reference": "#C-1042"})
        if p == "/errands/estimate":
            return self.reply(errand_estimate(b))
        if p == "/errands":
            est = errand_estimate(b)
            aika = next((a for a in AIKAS if a["id"] == b.get("aikaId")), AIKAS[0])
            eid = uuid.uuid4().hex[:8]
            ERRANDS[eid] = {"id": eid, "code": "#AK-%d" % (2000 + len(ERRANDS) + 41), "aika": aika, "request": b,
                            "distanceKm": est["distanceKm"], "total": est["total"], "createdAt": time.time()}
            return self.reply(errand_now(ERRANDS[eid]))
        if p.startswith("/errands/") and p.endswith("/rate"):
            e = ERRANDS.get(p.split("/")[2])
            if not e:
                return self.reply(None, 404, "Errand not found")
            e["rating"] = b.get("stars")
            return self.reply(errand_now(e))
        if p == "/travel/bookings":
            dep = next((d for d in DEPARTURES if d["id"] == b.get("departureId")), DEPARTURES[0])
            seats = b.get("seats", [])
            booking = {"id": uuid.uuid4().hex[:8], "code": "TR-" + uuid.uuid4().hex[:6].upper(), "park": PARK, "from": "Jos", "to": "Abuja",
                       "departs": day_label(None) + " · " + dep["time"], "seats": seats,
                       "total": sum(dep["price"] + (dep["frontRowExtra"] if s <= 2 else 0) for s in seats), "status": "CONFIRMED"}
            BOOKINGS.append(booking)
            return self.reply(booking)
        if p == "/rides/scheduled":
            return self.reply(dict(b, id=uuid.uuid4().hex[:8]))
        if p == "/driver/availability":
            STATE["online"] = bool(b.get("online"))
            return self.reply({"online": STATE["online"], "todayEarnings": 18400, "todayTrips": 12, "onlineMinutes": 320,
                               "commissionOwed": 3200, "commissionLimit": 5000})
        if p.startswith("/admin/errands/"):
            _, _, _, eid, verb = p.split("/")
            e = next((x for x in ADMIN_ERRANDS if x["id"] == eid), None)
            if not e:
                return self.reply(None, 404, "Errand not found")
            if verb == "confirm":
                e["status"] = "CONFIRMED"
                for a in AIKAS:
                    if a["id"] == e["aika"]["id"]:
                        a["available"] = False
            elif verb == "decline":
                e["status"] = "DECLINED"
            elif verb == "reassign":
                a = next((x for x in AIKAS if x["id"] == b.get("aikaId")), None)
                if a:
                    e["aika"] = {k: a[k] for k in ("id", "name", "available", "rating", "aikaId")}
            return self.reply(e)
        if p in ("/park/demand/actions", "/park/fares/apply"):
            return self.reply(None)
        if p == "/park/routes":
            PARK_ROUTES.append(dict(b, id=uuid.uuid4().hex[:6], distanceKm=None, duration=None, active=True, times=[]))
            return self.reply(PARK_ROUTES[-1])
        if p == "/park/departures":
            PARK_DEPARTURES.append({"id": uuid.uuid4().hex[:6], "time": b["time"].split()[0], "period": b["time"].split()[1], "route": next((x["name"] for x in PARK_ROUTES if x["id"] == b["routeId"]), ""),
                                    "plate": b["plate"], "driver": b["driver"], "status": "SCHEDULED", "seatsBooked": 0, "seats": b["seats"], "expected": 0, "boarded": 0})
            return self.reply(PARK_DEPARTURES[-1])
        if p == "/auth/register":
            return self.reply({"resentCount": 60000})
        if p == "/driver/onboarding/kyc":
            ONBOARD["step"] = max(ONBOARD["step"], 3)
            return self.reply(ONBOARD)
        if p == "/driver/commission/receipt":
            COMMISSION["receiptPending"] = True
            return self.reply(COMMISSION)
        if p.startswith("/driver/trip/") and DTRIP["trip"]:
            verb = p.rsplit("/", 1)[1]
            t = DTRIP["trip"]
            if verb == "start" and b.get("pin") != "4719":
                return self.reply(None, 422, "That PIN doesn't match. Ask the passenger to read it from their trip screen.")
            nxt = {"arrived": "ARRIVED", "start": "IN_TRIP", "complete": "COMPLETED", "cancel": "CANCELLED"}.get(verb)
            if nxt:
                t["status"] = nxt
            if nxt == "IN_TRIP":
                t.update(etaMin=14, distanceKm=5.2, instruction={"distanceM": 600, "text": "Keep left onto Ahmadu Bello Way", "turn": "LEFT"})
            return self.reply(t)
        if p.startswith("/driver/requests/"):
            if p.endswith("/accept"):
                DTRIP["trip"] = new_driver_trip()
            STATE["request"] = False
            return self.reply(None)
        if p == "/park/accepting":
            STATE["accepting"] = bool(b.get("accepting"))
            return self.reply(None)
        self.reply(None, 404, "Not found")

    def log_message(self, fmt, *args):
        print(self.command, self.path, flush=True)


ThreadingHTTPServer(("0.0.0.0", 8099), Handler).serve_forever()
