"""Live cursor demo: cursor positions cross WebSocket servers (chapter section 4.4)."""

import asyncio

from scenario import create_document_with_text, open_documents, open_editor, start_trace

from design_google_docs.models import Permission
from design_google_docs.tracing import print_trace


async def main() -> None:
    trace_context = start_trace("demo_presence")
    async with open_documents("alice", trace_context) as alice, open_documents("bob", trace_context) as bob:
        collaborators = {"bob": Permission.EDITOR}
        document_id = await create_document_with_text(alice, "Cursors", "Hello", collaborators, trace_context)
        async with open_editor(alice, document_id, "1", trace_context) as alice_editor:
            async with open_editor(bob, document_id, "2", trace_context) as bob_editor:
                await alice_editor.send_cursor(2)
                await bob_editor.wait_for_cursor("alice", 2)
                print(f"bob sees alice's cursor at {bob_editor.cursors['alice']}")
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
