# Section Word Count

A plugin for JetBrains editors that shows how many words each section of a Markdown or LaTeX document has.

1. Open a `.md`, `.markdown` or `.tex` file.
2. Choose **Tools | Count Words by Section**, or right-click in the editor.
3. Choose a heading to jump to it.

Each count includes subsections. Code blocks, comments, front matter, link addresses, citations and inline maths are left out. LaTeX counts are close estimates, because the document is read as text and not compiled.

To build it: `gradle buildPlugin` with Gradle 9 and Java 21. The file appears in `build/distributions`.

Written by Jonathan Naylor at [The Academic Papers UK](https://www.theacademicpapers.co.uk/), with AI help. MIT licence.
