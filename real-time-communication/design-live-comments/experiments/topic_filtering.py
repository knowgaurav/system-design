"""Topic-Based Subscription: broadcast versus targeted subscriptions."""

import asyncio

from common import compare

if __name__ == "__main__":
    asyncio.run(compare("topic_filtering"))
