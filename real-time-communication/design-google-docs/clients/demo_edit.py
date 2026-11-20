"""Edit flow demo: the chapter's BC example, two users on two WebSocket servers (section 6.1)."""

import asyncio

from scenario import create_document_with_text, open_documents, open_editor, start_trace

from design_google_docs.models import Permission
from design_google_docs.tracing import print_trace


async def main() -> None:
    trace_context = start_trace("demo_edit")
    async with open_documents("alice", trace_context) as alice, open_documents("bob", trace_context) as bob:
        collaborators = {"bob": Permission.EDITOR}
        document_id = await create_document_with_text(alice, "BC", "BC", collaborators, trace_context)
        async with open_editor(alice, document_id, "1", trace_context) as sam:
            async with open_editor(bob, document_id, "2", trace_context) as aditi:
                await asyncio.gather(sam.insert(0, "A"), aditi.insert(2, "D"))
                await sam.wait_for_version(3)
                await aditi.wait_for_version(3)
                print(f"sam sees {sam.content!r}, aditi sees {aditi.content!r}")
                assert sam.content == aditi.content == "ABCD"
    print_trace(trace_context.trace_id)


if __name__ == "__main__":
    asyncio.run(main())
