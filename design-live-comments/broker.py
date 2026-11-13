"""In-process Pub/Sub, deliberately NOT Redis or a durable message bus.

A central publish invokes one relay per region. Each relay republishes locally;
only gateways with viewers of that stream subscribe to the regional topic.
Real counterparts: Kafka / managed Pub/Sub -> regional relays -> Redis Pub/Sub.
"""

import threading
from typing import Callable, Dict

from models import Comment


class BrokerUnavailable(RuntimeError):
    pass


class Broker:
    def __init__(self, name: str) -> None:
        self.name = name
        self.available = True
        self.published = 0
        self._topics: Dict[str, Dict[int, Callable[[Comment], None]]] = {}
        self._next_token = 0
        self._lock = threading.RLock()

    def subscribe(self, topic: str, callback: Callable[[Comment], None]) -> Callable[[], None]:
        with self._lock:
            self._next_token += 1
            token = self._next_token
            self._topics.setdefault(topic, {})[token] = callback

        def unsubscribe() -> None:
            with self._lock:
                subscribers = self._topics.get(topic, {})
                subscribers.pop(token, None)
                if not subscribers:
                    self._topics.pop(topic, None)
        return unsubscribe

    def publish(self, topic: str, comment: Comment) -> None:
        if not self.available:
            raise BrokerUnavailable(self.name + " is unavailable")
        with self._lock:
            callbacks = list(self._topics.get(topic, {}).values())
            self.published += 1
        # Do not hold a broker lock while invoking another layer.
        for callback in callbacks:
            callback(comment)

    def subscriptions(self) -> dict:
        with self._lock:
            return {topic: len(callbacks) for topic, callbacks in self._topics.items()}


class RegionalRelay:
    def __init__(self, central: Broker, regional: Broker) -> None:
        self.stop = central.subscribe(
            "all-comments", lambda comment: regional.publish("comments:" + comment.stream_id, comment)
        )
