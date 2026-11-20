"""Document flow demo: create, share, read, and a viewer's edit rejected (chapter sections 4.1, 5)."""

import asyncio

from scenario import create_document_with_text, open_documents, open_editor, start_trace

from design_google_docs.models import Permission
from design_google_docs.tracing import print_trace


async def main() -> None:
    trace_context = start_trace("demo_document")
    async with open_documents("alice", trace_context) as alice, open_documents("bob", trace_context) as bob:
        collaborators = {"bob": Permission.VIEWER}
        document_id = await create_document_with_text(alice, "Notes", "Draft", collaborators, trace_context)
        content = await bob.read_content(document_id)
        print(f"bob reads {content.content!r} as {content.permission}")
        async with open_editor(bob, document_id, "2", trace_context) as bob_editor:
            await bob_editor.insert(5, " by bob")
            await bob_editor.wait_for_rejection()
            print(f"bob's edit rejected: {bob_editor.rejections[0]}")
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
