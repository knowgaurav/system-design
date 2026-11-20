"""Offline sync demo: edit offline, reconnect, pull, rebase, push (chapter section 7.1)."""

import asyncio

from scenario import create_document_with_text, open_documents, open_editor, start_trace

from design_google_docs.models import Permission
from design_google_docs.tracing import print_trace


async def main() -> None:
    trace_context = start_trace("demo_offline")
    async with open_documents("alice", trace_context) as alice, open_documents("bob", trace_context) as bob:
        collaborators = {"bob": Permission.EDITOR}
        document_id = await create_document_with_text(alice, "Offline", "BC", collaborators, trace_context)
        async with open_editor(alice, document_id, "1", trace_context) as alice_editor:
            async with open_editor(bob, document_id, "2", trace_context) as bob_editor:
                await alice_editor.disconnect()
                await alice_editor.insert(0, "A")
                await alice_editor.insert(3, "D")
                print(f"alice offline sees {alice_editor.content!r}, {len(alice_editor.pending)} edits queued")
                await bob_editor.insert(1, "!")
                await bob_editor.wait_for_version(2)
                await alice_editor.connect()
                await alice_editor.wait_for_version(4)
                await bob_editor.wait_for_version(4)
                print(f"after reconnect alice sees {alice_editor.content!r}, bob sees {bob_editor.content!r}")
                assert alice_editor.content == bob_editor.content == "AB!CD"
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
