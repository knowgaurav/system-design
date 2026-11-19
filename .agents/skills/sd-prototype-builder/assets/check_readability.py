"""Readability budgets for system design prototypes; `make check` runs this.

Usage: python check_readability.py src/<pkg> [clients experiments] [--line-budget 600]
The first path is the application package; the total line budget applies to it alone.
"""

import argparse
import ast
import io
import sys
import tokenize
from collections.abc import Iterator
from pathlib import Path

MAX_FUNCTION_BODY_LINES = 25
MAX_FILE_LINES = 150
MAX_NESTING_DEPTH = 2
MAX_COMPREHENSION_LINES = 4
DEFAULT_LINE_BUDGET = 600
EXEMPT_FILE_NAMES = frozenset({"tracing.py", "__init__.py"})
SKIPPED_DIRECTORY_NAMES = frozenset({".venv", "__pycache__"})
FLOW_FILE_NAME = "app.py"
PLUMBING_FUNCTION_NAMES = frozenset({"health", "lifespan", "main"})
TOOL_COMMENT_PREFIXES = ("# type:", "# noqa", "# pyright:")
NESTING_NODES = (ast.If, ast.For, ast.AsyncFor, ast.While, ast.Try, ast.TryStar, ast.Match)
SCOPE_NODES = (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef)
COMPREHENSION_NODES = (ast.ListComp, ast.SetComp, ast.DictComp, ast.GeneratorExp)

type FunctionNode = ast.FunctionDef | ast.AsyncFunctionDef
type Finding = tuple[int, str]


def body_without_docstring(function_node: FunctionNode) -> list[ast.stmt]:
    """Return the function's statements, skipping a leading docstring."""
    has_docstring = ast.get_docstring(function_node) is not None
    return function_node.body[1:] if has_docstring else function_node.body


def child_blocks(statement: ast.stmt) -> list[list[ast.stmt]]:
    """Return every statement list nested directly inside a compound statement."""
    blocks: list[list[ast.stmt]] = []
    for field_name in ("body", "orelse", "finalbody"):
        blocks.append(getattr(statement, field_name, []))
    blocks.extend(handler.body for handler in getattr(statement, "handlers", []))
    blocks.extend(match_case.body for match_case in getattr(statement, "cases", []))
    return blocks


def is_elif_branch(statement: ast.stmt, block: list[ast.stmt]) -> bool:
    """Tell whether the block is the `elif` continuation of an if statement."""
    if not isinstance(statement, ast.If) or block is not statement.orelse:
        return False
    return len(block) == 1 and isinstance(block[0], ast.If)


def nesting_depth(statements: list[ast.stmt], depth: int = 0) -> int:
    """Return the deepest control-flow nesting reached by the statements."""
    deepest = depth
    for statement in statements:
        if isinstance(statement, SCOPE_NODES):
            continue
        inner_depth = depth + 1 if isinstance(statement, NESTING_NODES) else depth
        deepest = max(deepest, inner_depth)
        for block in child_blocks(statement):
            block_depth = depth if is_elif_branch(statement, block) else inner_depth
            deepest = max(deepest, nesting_depth(block, block_depth))
    return deepest


def flow_function_findings(function_node: FunctionNode) -> Iterator[Finding]:
    """Yield the problems that apply only to step functions in a flow file."""
    name = function_node.name
    is_dunder = name.startswith("__") and name.endswith("__")
    if is_dunder or name in PLUMBING_FUNCTION_NAMES:
        return
    if ast.get_docstring(function_node) is None:
        yield function_node.lineno, f"'{name}' needs a one-line docstring naming its flow and step"
    if "_" not in name.strip("_"):
        yield function_node.lineno, f"'{name}' is a one-word name; use a verb and an object in the chapter's words"


def function_findings(function_node: FunctionNode, is_flow_file: bool) -> Iterator[Finding]:
    """Yield the budget, docstring, and naming problems of one function."""
    name = function_node.name
    statements = body_without_docstring(function_node)
    body_lines = (statements[-1].end_lineno or 0) - statements[0].lineno + 1 if statements else 0
    if body_lines > MAX_FUNCTION_BODY_LINES:
        limit = MAX_FUNCTION_BODY_LINES
        yield function_node.lineno, f"'{name}' body is {body_lines} lines (limit {limit}); split it by chapter step"
    depth = nesting_depth(statements)
    if depth > MAX_NESTING_DEPTH:
        limit = MAX_NESTING_DEPTH
        yield function_node.lineno, f"'{name}' nests {depth} levels deep (limit {limit}); extract the inner block"
    docstring = ast.get_docstring(function_node)
    if docstring is not None and "\n" in docstring:
        yield function_node.lineno, f"'{name}' docstring must be one line"
    if is_flow_file:
        yield from flow_function_findings(function_node)


def is_dense_expression(node: ast.AST) -> str | None:
    """Return why an expression is too dense to read, or None when it is fine."""
    if isinstance(node, ast.IfExp):
        inner_nodes = (inner for inner in ast.walk(node) if inner is not node)
        if any(isinstance(inner, ast.IfExp) for inner in inner_nodes):
            return "nested conditional expression; write it as if/else statements"
    if isinstance(node, ast.Assign):
        if isinstance(node.targets[0], ast.Tuple) and isinstance(node.value, ast.Tuple):
            return "tuple assignment; assign one name per line"
    if isinstance(node, COMPREHENSION_NODES):
        line_span = (node.end_lineno or node.lineno) - node.lineno + 1
        if len(node.generators) > 1 or line_span > MAX_COMPREHENSION_LINES:
            return "comprehension is too dense; write it as a loop"
    return None


def is_cast_call(node: ast.AST) -> bool:
    """Tell whether the node is a call to typing.cast."""
    if not isinstance(node, ast.Call):
        return False
    called_name = getattr(node.func, "id", None) or getattr(node.func, "attr", None)
    return called_name == "cast"


def expression_findings(tree: ast.Module, is_flow_file: bool) -> Iterator[Finding]:
    """Yield dense expressions and misplaced typing workarounds in one file."""
    for node in ast.walk(tree):
        reason = is_dense_expression(node)
        if reason is not None:
            yield getattr(node, "lineno", 1), reason
        if is_flow_file and is_cast_call(node):
            yield getattr(node, "lineno", 1), "cast() in a flow file; move typing workarounds into an adapter module"


def comment_findings(source: str, function_nodes: list[FunctionNode]) -> Iterator[Finding]:
    """Yield the comments written inside function bodies."""
    body_line_numbers: set[int] = set()
    for function_node in function_nodes:
        first_body_line = function_node.body[0].lineno
        body_line_numbers.update(range(first_body_line, (function_node.end_lineno or 0) + 1))
    for token in tokenize.generate_tokens(io.StringIO(source).readline):
        if token.type != tokenize.COMMENT or token.string.startswith(TOOL_COMMENT_PREFIXES):
            continue
        if token.start[0] in body_line_numbers:
            yield token.start[0], "comment inside a function; say it in the step's name or docstring"


def file_findings(file_path: Path) -> list[Finding]:
    """Return every readability problem in one Python file, in line order."""
    source = file_path.read_text(encoding="utf-8")
    tree = ast.parse(source, filename=str(file_path))
    is_flow_file = file_path.name == FLOW_FILE_NAME
    function_nodes = [node for node in ast.walk(tree) if isinstance(node, SCOPE_NODES[:2])]
    findings: list[Finding] = []
    line_count = len(source.splitlines())
    if line_count > MAX_FILE_LINES:
        findings.append((1, f"file is {line_count} lines (limit {MAX_FILE_LINES}); split it by service or flow"))
    for function_node in function_nodes:
        findings.extend(function_findings(function_node, is_flow_file))
    findings.extend(expression_findings(tree, is_flow_file))
    findings.extend(comment_findings(source, function_nodes))
    return sorted(findings)


def python_files(root_path: Path) -> list[Path]:
    """Return the checkable Python files under a path, in a stable order."""
    if not root_path.exists():
        return []
    candidates = [root_path] if root_path.is_file() else sorted(root_path.rglob("*.py"))
    checkable_files: list[Path] = []
    for candidate in candidates:
        is_exempt = candidate.name in EXEMPT_FILE_NAMES
        if not is_exempt and SKIPPED_DIRECTORY_NAMES.isdisjoint(candidate.parts):
            checkable_files.append(candidate)
    return checkable_files


def report_findings(root_path: Path) -> int:
    """Print the findings for every file under a path and return their count."""
    finding_count = 0
    for file_path in python_files(root_path):
        for line_number, message in file_findings(file_path):
            print(f"{file_path}:{line_number}  {message}")
            finding_count += 1
    return finding_count


def package_line_count(package_path: Path) -> int:
    """Return the total number of lines in the application package."""
    line_counts = [len(path.read_text(encoding="utf-8").splitlines()) for path in python_files(package_path)]
    return sum(line_counts)


def main() -> int:
    """Check every path given on the command line and return the exit code."""
    argument_parser = argparse.ArgumentParser(description="Check readability budgets.")
    argument_parser.add_argument("paths", nargs="+", type=Path)
    argument_parser.add_argument("--line-budget", type=int, default=DEFAULT_LINE_BUDGET)
    arguments = argument_parser.parse_args()
    finding_count = sum(report_findings(root_path) for root_path in arguments.paths)
    package_path: Path = arguments.paths[0]
    package_lines = package_line_count(package_path)
    line_budget: int = arguments.line_budget
    if package_lines > line_budget:
        print(f"{package_path}  package is {package_lines} lines (budget {line_budget}); cut what the chapter doesn't teach")
        finding_count += 1
    verdict = "passed" if finding_count == 0 else f"failed with {finding_count} finding(s)"
    print(f"readability check {verdict} ({package_lines}/{line_budget} package lines)")
    return 1 if finding_count else 0


if __name__ == "__main__":
    sys.exit(main())
