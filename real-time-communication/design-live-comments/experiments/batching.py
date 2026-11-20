"""Message Batching: event-frame overhead versus latency on identical input."""

import asyncio

from common import compare

if __name__ == "__main__":
    asyncio.run(compare("batching"))
