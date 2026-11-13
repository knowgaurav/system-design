"""Run python3 demo.py. No services, packages, frontend, or test suite needed."""

import argparse
import json
import os
import time

from broker import BrokerUnavailable
from comment_service import LiveComments
from gateway import ConnectionClosed, sse_frame


def show(label: str, value: object) -> None:
    print("\n" + label)
    print(json.dumps(value, indent=2, ensure_ascii=False))


def run(database: str) -> None:
    app = LiveComments(database)
    try:
        app.store.create_stream("match-1", time.time_ns() // 1_000_000 - 20_000)
        app.store.create_stream("concert-1")
        us1, us2, eu = (app.gateways[name] for name in ("us-1", "us-2", "eu-1"))
        alice, bob = us1.connect("match-1"), us1.connect("match-1")
        carol, dave = us2.connect("match-1"), eu.connect("match-1")
        unrelated = eu.connect("concert-1")

        def post(text: str, key: str) -> dict:
            return app.service.post("match-1", "u1", "Alice", text, key)

        def drain(viewer):
            return viewer.next_batch(timeout=0, batch_window=0)

        print("1. FIRST VIEWER subscribes a gateway; extra viewers share its topic subscription.")
        show("US broker: two gateways, NOT three individual subscribers", app.regions["us"].subscriptions())
        show("Gateway viewer counts", {name: gateway.state() for name, gateway in app.gateways.items()})

        print("\n2. ACCEPT = persist comment + outbox row in one transaction.")
        accepted = post("GOAL! What a shot!", "phone-message-1")
        show("HTTP POST would return 202", accepted)
        show("Outbox before dispatch", app.store.inspect()["outbox"])
        show("Alice before dispatch (nothing has been published)", [c.comment_id for c in drain(alice)])
        print("Worker publishes once centrally -> US/EU relays -> gateways -> viewer queues.")
        app.worker.flush()
        for name, viewer in (("Alice / US-1", alice), ("Bob / US-1", bob),
                             ("Carol / US-2", carol), ("Dave / EU-1", dave),
                             ("Unrelated concert viewer", unrelated)):
            show(name, [c.comment_id for c in drain(viewer)])
        first_id = accepted["comment"]["comment_id"]
        show("Retry with SAME client_message_id: same row, no second publish", post("GOAL! What a shot!", "phone-message-1"))

        print("\n3. BATCHING: two comments become one SSE event (normally a 100 ms window).")
        post("Unbelievable!", "phone-message-2")
        post("Watch the replay!", "phone-message-3")
        app.worker.flush()
        print(sse_frame(drain(alice)))
        drain(bob)
        drain(carol)

        print("4. RECONNECT: Dave disconnects without consuming comments 2 and 3.")
        eu.disconnect(dave)
        post("Dave is offline for this one.", "phone-message-4")
        app.worker.flush()
        dave = eu.connect("match-1", after=first_id)
        show("Last-Event-ID=1 catches up FROM STORAGE, not ephemeral Pub/Sub",
             [c.comment_id for c in drain(dave)])
        for viewer in (alice, bob, carol):
            drain(viewer)

        print("\n5. REGIONAL OUTAGE: accepted comments stay in the durable outbox.")
        app.regions["eu"].available = False
        post("Still accepted while EU delivery is down.", "phone-message-5")
        try:
            app.worker.flush()
        except BrokerUnavailable as error:
            print("Simulated failure:", error)
        show("Pending comment IDs", [c.comment_id for c in app.store.pending()])
        app.regions["eu"].available = True
        app.worker.flush()
        show("US received a publish retry but emits comment 5 only once", [c.comment_id for c in drain(alice)])
        show("EU receives comment 5 after recovery", [c.comment_id for c in drain(dave)])
        for viewer in (bob, carol):
            drain(viewer)

        print("\n6. SLOW VIEWER: a bounded queue protects everyone else.")
        slow = us2.connect("match-1")
        slow.queue_size = 1  # Tiny only so the example overflows immediately.
        post("First burst comment", "phone-message-6")
        post("Second burst comment", "phone-message-7")
        app.worker.flush()
        try:
            drain(slow)
        except ConnectionClosed as error:
            print("Slow viewer disconnected:", error)
        us2.disconnect(slow)
        show("Healthy viewer is unaffected", [c.comment_id for c in drain(carol)])

        print("\n7. PLAYBACK: query a time window, then page by stable comment ID.")
        cursor = None
        while True:
            page = app.service.playback("match-1", start_time=0, duration=180,
                                        limit=2, pagination_token=cursor)
            show("Playback page", {
                "comments": [{"id": c["comment_id"], "offset_ms": c["offset_ms"],
                              "text": c["comment_text"]} for c in page["comments"]],
                "next_pagination_token": page["next_pagination_token"],
                "next_start_time": page["next_start_time"],
            })
            cursor = page["next_pagination_token"]
            if cursor is None:
                break
        show("Seeking to an empty part of the recording", app.service.playback("match-1", 900, 180))
        show("Actual SQLite rows (inspect the schema in storage.py)", app.store.inspect())

        for gateway in app.gateways.values():
            gateway.close()
        show("Last viewer leaves: regional subscriptions disappear",
             {name: broker.subscriptions() for name, broker in app.regions.items()})
        if database != ":memory:":
            print("\nDatabase preserved at", os.path.abspath(database))
    finally:
        app.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--db", default=":memory:", help="Optional NEW SQLite file to keep and inspect")
    args = parser.parse_args()
    if args.db != ":memory:" and os.path.exists(args.db):
        parser.error("choose a new --db path; the demo will not overwrite your existing data")
    run(args.db)
