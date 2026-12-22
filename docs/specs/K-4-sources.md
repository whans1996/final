# K-4 출처 이용 조건 조사 (2026-12-22)

> 새 출처를 `data/datasets.json` DS-01에 등록하기 전에 보는 조사 기록이다. 공개된 조건을 읽은 결과이며 법률 자문이 아니다. S = 출처를 밝히고 요약, Q = 직접 쓰고 짧은 인용, L = 직접 쓰고 링크만.

All pages checked on **2026-12-22**. Licences were read from the documentation repository's licence file (or GitHub's licence detection on that file, for standard licences), the docs-site footer, or the publisher's terms page. This is a reading of published terms, not legal advice.

How the use labels map to DS-01 in `data/datasets.json` (same conventions the project already follows):

| Label here | Means | Existing DS-01 precedent |
|---|---|---|
| **S** summarise | Summarise in Korean with attribution and link; short quotes also fine | Vue, React, Spring, Docker |
| **Q** short quote | Write in own words + link; a short, unmodified, credited quote is allowed; no translation or close paraphrase | RFC |
| **L** link only | Write entirely in own words, link, no quote | Oracle, MySQL, Gradle, MDN (link + own words) |

## What licence covers each documentation source, and what may we do with it?

### Takeaway
Counting the OWASP, Microsoft and Spring items separately, 40 of 58 requested sources carry a permissive or attribution-only licence and can be summarised with credit (for KISA, one guide only). Microsoft Learn depends on the page's repository. The other 17 are own-words or link-only sources because of ShareAlike, NonCommercial, NoDerivatives, copyleft, proprietary or unconfirmed terms: AWS, OWASP (3), W3C, MongoDB, Redis, Elasticsearch, Google SRE book, Terraform, Grafana, Tailwind, Apple, Martin Fowler, Microsoft Architecture Center, OpenAI and Anthropic.

### Cited Findings

**Attribution or permissive (S)**
- Kubernetes: footer says documentation is distributed under CC BY 4.0 — [kubernetes.io](https://kubernetes.io/docs/home/), [LICENSE](https://github.com/kubernetes/website/blob/main/LICENSE)
- OpenTelemetry: footer "Docs CC BY 4.0"; code has a separate LICENSE-CODE — [opentelemetry.io](https://opentelemetry.io/docs/), [LICENSE](https://github.com/open-telemetry/opentelemetry.io/blob/main/LICENSE)
- Prometheus: docs repository is Apache-2.0 — [LICENSE](https://github.com/prometheus/docs/blob/main/LICENSE)
- Nginx: nginx.org links a BSD 2-clause licence; the site's source repository carries the same — [nginx.org/LICENSE](https://nginx.org/LICENSE), [repo LICENSE](https://github.com/nginx/nginx.org/blob/main/LICENSE)
- Kafka: site footer puts the website contents under Apache License v2 and lists ASF trademarks — [kafka.apache.org](https://kafka.apache.org/documentation/), [LICENSE](https://github.com/apache/kafka/blob/trunk/LICENSE)
- Airflow: Apache-2.0; docs live in the same repository — [LICENSE](https://github.com/apache/airflow/blob/main/LICENSE)
- Spark: every docs page source carries an Apache-2.0 header — [docs/index.md](https://github.com/apache/spark/blob/master/docs/index.md), [LICENSE](https://github.com/apache/spark/blob/master/LICENSE)
- PostgreSQL: permission to use, copy, modify and distribute "this software and its documentation" without fee if the notice is kept — [Legal Notice](https://www.postgresql.org/docs/current/legalnotice.html)
- Node.js: API docs are in the MIT-licensed core repository; the nodejs.org site repository is also MIT — [node LICENSE](https://github.com/nodejs/node/blob/main/LICENSE), [nodejs.org LICENSE](https://github.com/nodejs/nodejs.org/blob/main/LICENSE)
- Express: docs repository is CC-BY-4.0 — [LICENSE.md](https://github.com/expressjs/expressjs.com/blob/main/LICENSE.md)
- NestJS: docs repository is MIT; site footer says MIT — [LICENSE](https://github.com/nestjs/docs.nestjs.com/blob/master/LICENSE), [docs.nestjs.com](https://docs.nestjs.com/)
- FastAPI: MIT, docs in the same repository — [LICENSE](https://github.com/fastapi/fastapi/blob/master/LICENSE)
- Python: "Python software and documentation are licensed under the Python Software Foundation License Version 2"; doc code examples are also 0BSD — [History and License](https://docs.python.org/3/license.html)
- pandas and scikit-learn: BSD-3-Clause, docs in the same repositories — [pandas LICENSE](https://github.com/pandas-dev/pandas/blob/main/LICENSE), [scikit-learn COPYING](https://github.com/scikit-learn/scikit-learn/blob/main/COPYING)
- PyTorch: BSD-style 3-clause text with a no-endorsement clause; the tutorials repository is BSD-3-Clause — [LICENSE](https://github.com/pytorch/pytorch/blob/main/LICENSE), [tutorials LICENSE](https://github.com/pytorch/tutorials/blob/main/LICENSE)
- Hugging Face: Transformers docs and the Hub docs repository are Apache-2.0 — [transformers LICENSE](https://github.com/huggingface/transformers/blob/main/LICENSE), [hub-docs LICENSE](https://github.com/huggingface/hub-docs/blob/main/LICENSE)
- Google Gemini: the documentation policy puts docs under CC BY 4.0 and code under Apache 2.0. The old address `ai.google.dev/gemini-api/docs` now redirects to `aistudio.google.com/docs` — [Documentation policy](https://aistudio.google.com/docs/documentation-policy.md)
- Model Context Protocol: documentation contributions are CC-BY-4.0, new specification text is Apache-2.0, and older un-relicensed contributions stay MIT — [LICENSE](https://github.com/modelcontextprotocol/modelcontextprotocol/blob/main/LICENSE)
- LangChain: docs repository is MIT — [LICENSE](https://github.com/langchain-ai/docs/blob/main/LICENSE)
- Spring AI, Spring Data Redis, Spring for Apache Kafka, Spring Batch: Apache-2.0, docs in the same repositories — [spring-ai](https://github.com/spring-projects/spring-ai/blob/main/LICENSE), [spring-data-redis](https://github.com/spring-projects/spring-data-redis/blob/main/LICENSE.txt), [spring-kafka](https://github.com/spring-projects/spring-kafka/blob/main/LICENSE), [spring-batch](https://github.com/spring-projects/spring-batch/blob/main/LICENSE)
- Spring Data Redis reference adds a page notice: copies are allowed if free of charge and carrying the copyright notice (same notice DS-01 already records for Spring Data JPA) — [reference](https://docs.spring.io/spring-data/redis/reference/)
- QueryDSL: the reference manual grants use, modification and redistribution under Apache-2.0; the maintained OpenFeign fork's site is also Apache-2.0 — [reference](http://querydsl.com/static/querydsl/latest/reference/html/), [OpenFeign site](https://openfeign.github.io/querydsl/)
- Next.js, Redux Toolkit, Vitest, Storybook: MIT, `docs` folder inside the MIT repository — [Next.js](https://github.com/vercel/next.js/blob/canary/license.md), [Redux Toolkit](https://github.com/reduxjs/redux-toolkit/blob/master/LICENSE), [Vitest](https://github.com/vitest-dev/vitest/blob/main/LICENSE), [Storybook](https://github.com/storybookjs/storybook/blob/next/LICENSE)
- Testing Library: docs repository is MIT — [LICENSE](https://github.com/testing-library/testing-library-docs/blob/main/LICENSE)
- TanStack Query: `docs` folder is inside an MIT repository; contradicted by the site terms, which claim ownership of site content and forbid reproducing or modifying it without written permission — [LICENSE](https://github.com/TanStack/query/blob/main/LICENSE); [site terms](https://tanstack.com/terms)
- Playwright: docs-site repository is CC-BY-4.0 with separate LICENSE-CODE; the main repository is Apache-2.0 — [playwright.dev LICENSE](https://github.com/microsoft/playwright.dev/blob/main/LICENSE), [playwright LICENSE](https://github.com/microsoft/playwright/blob/main/LICENSE)
- web.dev: page footer says CC BY 4.0, code Apache 2.0. The archived source repository says CC BY 3.0, so cite the live footer — [web.dev](https://web.dev/articles/vitals?hl=en), [Site Policies](https://developers.google.com/terms/site-policies?hl=en); older text in [archived LICENSE](https://github.com/GoogleChrome/web.dev/blob/main/LICENSE)
- Android Developers: documentation is Apache 2.0, other site content CC BY 2.5; Google trademarks excluded — [Content License](https://developer.android.com/license)
- Flutter: docs-site footer says CC BY 4.0, code 3-clause BSD; the repository LICENSE file still says CC BY 3.0 — [docs.flutter.dev](https://docs.flutter.dev/), [LICENSE](https://github.com/flutter/website/blob/main/LICENSE)
- Kotlin: the contribution page says source code, tooling, documentation and the website are covered by the project's Apache 2.0 licence — [Contribute](https://kotlinlang.org/docs/contribute.html), [site repo LICENSE](https://github.com/JetBrains/kotlin-web-site/blob/master/LICENSE)
- ISTQB Glossary V4.8.2: footer says content is CC BY 4.0 unless noted — [glossary.istqb.org](https://glossary.istqb.org/en_US/search)
- 12factor.net: the original text's repository is MIT (Adam Wiggins); the new community edition repository is CC BY 4.0. The site footer shows a Salesforce copyright line — [heroku/12factor LICENSE](https://github.com/heroku/12factor/blob/main/LICENSE), [twelve-factor README](https://github.com/twelve-factor/twelve-factor/blob/next/README.md), [12factor.net](https://12factor.net/)
- NIST Technical Series (SP 800 etc.): NIST-employee works have no US copyright; outside the US the public gets a royalty-free worldwide right to reprint and make derivative works, with the recommended citation plus "Republished courtesy of the National Institute of Standards and Technology." Third-party-authored parts may be copyrighted — [NIST statement](https://www.nist.gov/open/copyright-fair-use-and-licensing-statements-srd-data-software-and-technical-series-publications)
- KISA "소프트웨어 개발 보안 가이드" (2021.12.29): the post states it may be used under 공공누리 "출처표시" — [KISA post](https://www.kisa.or.kr/2060204/form?postSeq=5&lang_type=KO&page=1). 공공누리 제1유형 allows commercial use and derivative works with attribution — [KOGL](https://www.kogl.or.kr/info/license.do)

**ShareAlike, NonCommercial or NoDerivatives (Q or L)**
- AWS docs: documentation on docs.aws.amazon.com is CC-BY-SA-4.0, code in it MIT-0 — [AWS Site Terms](https://aws.amazon.com/terms/)
- OWASP Top 10 and Cheat Sheet Series: CC BY-SA 4.0 — [Top10 LICENSE](https://github.com/OWASP/Top10/blob/master/LICENSE), [CheatSheetSeries LICENSE](https://github.com/OWASP/CheatSheetSeries/blob/master/LICENSE.md)
- OWASP LLM Top 10: the GenAI site is CC BY-SA 4.0. The current edition is **2026 (published 2026-08-04)**, and the old repository is now an archive — [genai.owasp.org](https://genai.owasp.org/llm-top-10/), [old repo README](https://github.com/OWASP/www-project-top-10-for-large-language-model-applications/blob/main/README.md)
- W3C/WCAG: the W3C Document License permits copying with link, copyright notice and status, but grants no right to modify or make derivatives, apart from an implementation-support exception — [Document License 2023](https://www.w3.org/copyright/document-license-2023/). W3C's FAQ covers excerpts and allows translations under conditions — [Intellectual rights](https://www.w3.org/copyright/intellectual-rights/)
- Google SRE book: CC BY-NC-ND 4.0, © 2017 Google, published by O'Reilly. The workbook has the same licence — [SRE book](https://sre.google/sre-book/table-of-contents/), [workbook](https://sre.google/workbook/table-of-contents/)
- Elasticsearch docs: CC BY-NC-ND 4.0 — [docs-content LICENSE](https://github.com/elastic/docs-content/blob/main/LICENSE). The site terms separately forbid copying, translating or deriving from site content — [Elastic Terms of Use](https://www.elastic.co/legal/terms-of-use)
- MongoDB manual: CC BY-NC-SA 3.0 US — [About the documentation](https://www.mongodb.com/docs/manual/about/). The site terms forbid redistribution or copying without written permission — [Terms of Use](https://www.mongodb.com/legal/terms-of-use)
- Redis docs: CC BY-NC-SA 4.0, with some older portions CC BY-SA 4.0 — [redis/docs LICENSE](https://github.com/redis/docs/blob/main/LICENSE). The site terms forbid republishing any site material without written permission — [Redis site terms](https://redis.io/legal/redis-website-terms-of-use/)

**Source-available, copyleft or all rights reserved (L)**
- Terraform docs: the unified docs repository is under Business Source License 1.1 (licensor IBM). It allows copying and derivatives, limits competitive hosted or embedded use, and converts to MPL 2.0 after four years — [web-unified-docs LICENSE](https://github.com/hashicorp/web-unified-docs/blob/main/LICENSE)
- Grafana: docs sit in the main repository, whose default licence is AGPL-3.0-only, and `docs/` is not on the exception list — [LICENSING.md](https://github.com/grafana/grafana/blob/main/LICENSING.md)
- Tailwind CSS docs: "not licensed under an open-source license"; source is available only as an educational resource and for small fixes. The MIT licence covers only the framework — [docs README](https://github.com/tailwindlabs/tailwindcss.com/blob/main/README.md)
- Apple: no part of the site may be copied, translated or republished without written consent; downloadable material is for personal, non-commercial use — [Apple Website Terms of Use](https://www.apple.com/legal/internet-services/terms/site.html)
- Martin Fowler: republishing an article on another site is refused ("The short answer is no"), linking needs no permission, and translations are tolerated with a link to the original — [FAQ](https://martinfowler.com/faq.html)
- Microsoft Learn: many public content repositories are CC-BY-4.0 with MIT-type LICENSE-CODE (e.g. azure-docs, learn, dotnet/docs) — [azure-docs](https://github.com/MicrosoftDocs/azure-docs/blob/main/LICENSE), [learn](https://github.com/MicrosoftDocs/learn/blob/main/LICENSE). Default Learn terms are personal, non-commercial use, but an explicit document licence overrides them — [Terms of Use](https://learn.microsoft.com/en-us/legal/termsofuse)

### Inferences
- Copyright protects wording, not facts. An originally written Korean card that only checks facts against a page and links to it should not be an adaptation under any of these licences; a translation or close paraphrase could be. That is why SA/NC/ND sources are marked "own words + link", matching how DS-01 already treats MDN and Pro Git.
- One quote per card from a CC BY-SA or W3C source is low risk if it is unmodified, short, marked as a quote and credited. The project should not treat NC licences as satisfied merely because the site is free: the repository is public and others may reuse the text.
- For S sources under Apache/MIT/BSD, attribution duties attach to copying substantial portions. The one reference link plus source name meets the project's own credit rule; copying code examples or long passages would need the licence notice too.
- Permissively licensed substitutes exist for three restricted sources. OpenSearch documentation is Apache-2.0 ([LICENSE](https://github.com/opensearch-project/documentation-website/blob/main/LICENSE)) and can support search-engine concepts. The Swift book is Apache-2.0 ([LICENSE.txt](https://github.com/swiftlang/swift-book/blob/main/LICENSE.txt)) and can support iOS language concepts. Valkey documentation is CC BY-SA 4.0 ([COPYRIGHT](https://github.com/valkey-io/valkey-doc/blob/main/COPYRIGHT)), still ShareAlike but without the NC condition. Cards should name the product they describe, since these are forks or separate projects.
- Google Cloud Architecture Framework pages are CC BY 4.0 ([footer](https://docs.cloud.google.com/architecture/framework)) and could stand in for the Azure Architecture Center on design patterns.
- Do not use logos or imply endorsement. The pages read for AWS, Apache projects, Google/Android, W3C, OWASP and MIT all reserve their names or marks separately from the content licence.

### Gaps
- **OpenAI docs**: no licence statement found on developers.openai.com. The MIT licence on `openai-cookbook` covers only the cookbook ([LICENSE](https://github.com/openai/openai-cookbook/blob/main/LICENSE)). Unconfirmed; treat as L.
- **Anthropic docs**: no licence statement found on platform.claude.com. The commercial terms count documentation as part of the Services and grant no rights to the other party's content beyond what is stated ([Commercial Terms](https://www.anthropic.com/legal/commercial-terms)). The MIT licence on `claude-cookbooks` covers only the cookbooks ([LICENSE](https://github.com/anthropics/claude-cookbooks/blob/main/LICENSE)). Unconfirmed; treat as L.
- **Azure Architecture Center**: pages point to `MicrosoftDocs/architecture-center`, which returned 404, so its licence could not be read. Unconfirmed; treat as L under the default Learn terms.
- **KISA in general**: no site-wide copyright policy page found. The licence is per document: the "보안약점 진단가이드 (2021)" post shows no 공공누리 mark ([post](https://www.kisa.or.kr/2060204/form?postSeq=9&page=1)). Check each guide before use.
- **ISTQB syllabi and sample exams** have their own notices and were not verified; the CC BY 4.0 finding covers the glossary site only.
- For repository-level licences, no per-page licence exception was searched for. Images and embedded third-party material were not checked.

## Which sources forbid automated fetching by a small fact-checking script?

### Takeaway
No robots.txt that could be read blocks the documentation path for a generic user agent. But the written terms of AWS, Redis, MongoDB, Elastic, Apple and Grafana prohibit robots or scraping, so the checking script should skip them. OpenAI, Anthropic and JetBrains terms contain similar clauses whose reach over their docs sites is unclear.

### Cited Findings

**Terms explicitly prohibit robots/scraping (exclude from the script)**
- AWS: the site licence excludes "any use of data mining, robots, or similar data gathering and extraction tools" — [AWS Site Terms](https://aws.amazon.com/terms/)
- Redis: users may not use any robot, spider or other automated device to access the site, or monitor or scrape it — [Redis site terms](https://redis.io/legal/redis-website-terms-of-use/). Its robots.txt nevertheless allows all and signals `ai-input=yes` — [robots.txt](https://redis.io/robots.txt)
- MongoDB: prohibits any robot, spider or automatic process to retrieve, index or data-mine the site — [Terms of Use](https://www.mongodb.com/legal/terms-of-use)
- Elastic: prohibits "deep-link", page scraping and any robot, spider or equivalent manual process — [Terms of Use](https://www.elastic.co/legal/terms-of-use)
- Apple: prohibits any deep-link, page-scrape, robot, spider or other automatic device to access, copy or monitor content — [Terms of Use](https://www.apple.com/legal/internet-services/terms/site.html)
- Grafana: prohibits any means to "scrape, index, data mine, or crawl" the Service, including site information — [Terms](https://grafana.com/legal/terms/). Its docs pages, however, advertise Markdown versions for automated readers — [docs](https://grafana.com/docs/grafana/latest/)

**Similar clause, unclear reach**
- OpenAI: users may not "automatically or programmatically extract data or Output" from the Services — [Terms of Use](https://openai.com/policies/terms-of-use/); docs robots.txt allows all — [robots.txt](https://developers.openai.com/robots.txt)
- Anthropic: consumer terms bar crawling, scraping and bot access except as permitted — [Consumer Terms](https://www.anthropic.com/legal/consumer-terms); the docs host publishes an llms.txt and its robots.txt does not block `/docs` — [llms.txt](https://platform.claude.com/llms.txt)
- JetBrains: website terms bar data mining and robots — [Terms of Use](https://www.jetbrains.com/legal/docs/company/useterms/); whether they govern kotlinlang.org was not confirmed. kotlinlang.org robots.txt allows docs — [robots.txt](https://kotlinlang.org/robots.txt)

**Allowed, with conditions**
- Google: automated access is prohibited only where it violates machine-readable instructions such as robots.txt — [Google Terms](https://policies.google.com/terms). Docs paths on web.dev, developer.android.com and aistudio.google.com are not blocked — [web.dev robots](https://web.dev/robots.txt), [Android robots](https://developer.android.com/robots.txt), [AI Studio robots](https://aistudio.google.com/robots.txt)
- Crawl-delay values to respect: csrc.nist.gov 10 s, docs.spring.io 1 s, docs.aws.amazon.com 5 s — [NIST CSRC](https://csrc.nist.gov/robots.txt), [Spring](https://docs.spring.io/robots.txt), [AWS](https://docs.aws.amazon.com/robots.txt)
- docs.python.org disallows some paths, but `/3/` is allowed — [robots.txt](https://docs.python.org/robots.txt)

### Inferences
- For CC/Apache/MIT docs the simplest compliant route is to read the source files from the public GitHub repository instead of the website. That avoids website terms such as TanStack's. For AWS, Redis, Elastic, MongoDB, Grafana and Apple, a person should open the page in a browser to verify facts.
- A link checker (HEAD request) is also an "automated device" under Redis, Apple and Elastic wording. Exempt those hosts from any automated link check too.
- Elastic's "deep-link" ban makes even a direct docs link awkward if read literally. OpenSearch docs avoid the question.

### Gaps
- HashiCorp's terms page returned HTTP 429 twice, so its automated-access clause is unread; developer.hashicorp.com robots.txt allows all. IBM's general terms permit crawling only as robots.txt allows ([IBM terms](https://www.ibm.com/legal/terms)), but whether they apply to HashiCorp sites was not confirmed.
- Broadcom's terms page (linked from Spring docs) returned no readable text, so no conclusion for docs.spring.io beyond robots.txt.
- www.kisa.or.kr returned an error (400/403) for robots.txt, and no automated-access policy was found.
- No robots.txt (404) on scikit-learn.org, nextjs.org, tailwindcss.com, redux-toolkit.js.org, 12factor.net, nvlpubs.nist.gov or pages.cs.wisc.edu. querydsl.com robots.txt could not be fetched.
- No automated-access clause was found in the text read for Microsoft Learn, Linux Foundation/LF Projects, Hugging Face, PostgreSQL policies or TanStack. Terms for the other sources were not searched.

## Which open textbooks and course materials can support CS theory cards, and under what licence?

### Takeaway
The best summarisable sources are Jeff Erickson's *Algorithms* (CC BY 4.0), OpenDSA (MIT), *Computer Networks: A Systems Approach* (CC BY 4.0) and NIST publications. OSTEP, Dive into Systems and MIT OCW are excellent but link-only. OpenStax should not be used at all for AI-assisted card writing.

### Cited Findings
- **OSTEP** (operating systems): free chapter PDFs. No open licence statement was found on the book page; the authors ask instructors to link directly to chapters rather than copy them — [OSTEP](https://pages.cs.wisc.edu/~remzi/OSTEP/)
- **Dive into Systems** (architecture, C, OS): CC BY-NC-ND 4.0 — [book](https://diveintosystems.org/book/)
- **Algorithms, Jeff Erickson**: the textbook is CC BY 4.0; his other lecture notes are CC BY-NC-SA 4.0. He asks for a link back to the page — [book page](https://jeffe.cs.illinois.edu/teaching/algorithms/)
- **OpenDSA** (data structures, algorithms): chapter source files state they are distributed under an MIT licence — [Quicksort.rst](https://github.com/OpenDSA/OpenDSA/blob/master/RST/en/Sorting/Quicksort.rst), [licence](https://github.com/OpenDSA/OpenDSA/blob/master/MIT-license.txt)
- **Computer Networks: A Systems Approach**: book repository licence is CC BY 4.0 — [LICENSE](https://github.com/SystemsApproach/book/blob/master/LICENSE), [book](https://book.systemsapproach.org/)
- **MIT OCW**: CC BY-NC-SA 4.0; MIT name and logos restricted. AI training on OCW content carries extra attribution and non-commercial conditions — [Terms](https://ocw.mit.edu/pages/privacy-and-terms-of-use/)
- **OpenStax Introduction to Computer Science**: CC BY-NC-SA, and the book "may not be used in the training of large language models or otherwise be ingested into large language models or generative AI offerings" without prior written permission — [book page](https://openstax.org/books/introduction-computer-science/pages/1-introduction)
- **Think OS** (Allen Downey): CC BY-NC 3.0 — [Green Tea Press](https://greenteapress.com/wp/think-os/)
- **NIST** (security, cryptography, cloud definitions): reuse with citation, see above — [NIST statement](https://www.nist.gov/open/copyright-fair-use-and-licensing-statements-srd-data-software-and-technical-series-publications)
- **SWEBOK v4** (software engineering, design): personal non-commercial use only; may not be reproduced, shared or posted — [IEEE CS](https://www.computer.org/education/bodies-of-knowledge/software-engineering)
- **Refactoring.Guru** (design patterns, principles): copyrighted, but its policy allows citing any text that is not a substantial part of the article, and up to 10 illustrations, with a hyperlink to the page — [Content Usage Policy](https://refactoring.guru/content-usage-policy)
- **CS:APP** site is © 2015 Bryant and O'Hallaron; no open licence shown — [csapp.cs.cmu.edu](https://csapp.cs.cmu.edu/)

### Inferences
- Suggested reference per theory area: OS → OSTEP (link, own words); algorithms and data structures → OpenDSA or Erickson; computer architecture → Dive into Systems (link, own words); networks → Systems Approach plus the already-registered RFCs; security → NIST and the KISA 개발 보안 가이드; design principles → Refactoring.Guru (short quote) or Martin Fowler (link).
- Because cards are drafted with AI, pasting OpenStax text into a prompt would breach its condition even if the card itself were original.

### Gaps
- OSTEP's exact copyright terms inside the PDFs were not read; "no open licence" means none was found on the main page.
- The deployed OpenDSA web page shows no licence text; the MIT finding comes from source files.
- No permissively licensed, authoritative computer-architecture textbook was found in this pass.

## Final table

Fetching column: "robots OK" = robots.txt does not block the docs path for a generic agent. "Terms not checked" is stated once here and applies wherever only robots is mentioned. The use column is written so it can be pasted into the DS-01 `use` field.

| Source | Docs URL | Docs licence | Licence URL | Allowed use | Fetching restrictions | Status |
|---|---|---|---|---|---|---|
| Kubernetes | https://kubernetes.io/docs/ | CC-BY-4.0 | https://github.com/kubernetes/website/blob/main/LICENSE | summarise (출처 표기 후 요약·링크·짧은 인용) | robots OK; no clause found in LF terms | confirmed |
| Terraform | https://developer.hashicorp.com/terraform/docs | BUSL-1.1 (→ MPL-2.0 after 4 years) | https://github.com/hashicorp/web-unified-docs/blob/main/LICENSE | link only (링크·직접 작성) | robots OK; terms page unread (HTTP 429) | licence confirmed, terms unconfirmed |
| AWS docs | https://docs.aws.amazon.com/ | CC-BY-SA-4.0 / code MIT-0 | https://aws.amazon.com/terms/ | short quote (링크·직접 작성, 글 각색 금지) | **Terms forbid robots**; crawl-delay 5 | confirmed |
| Nginx | https://nginx.org/en/docs/ | BSD-2-Clause | https://nginx.org/LICENSE | summarise (요약·링크·짧은 인용) | robots OK | confirmed |
| Prometheus | https://prometheus.io/docs/ | Apache-2.0 | https://github.com/prometheus/docs/blob/main/LICENSE | summarise (요약·링크·짧은 인용) | robots OK | confirmed |
| Grafana | https://grafana.com/docs/ | AGPL-3.0-only (repo default) | https://github.com/grafana/grafana/blob/main/LICENSING.md | link only (링크·직접 작성, 카피레프트) | **Terms forbid scraping**, though Markdown is offered to automated readers | confirmed (by repo default) |
| OpenTelemetry | https://opentelemetry.io/docs/ | CC-BY-4.0 | https://github.com/open-telemetry/opentelemetry.io/blob/main/LICENSE | summarise (출처 표기) | robots OK | confirmed |
| Apache Kafka | https://kafka.apache.org/documentation/ | Apache-2.0 | https://github.com/apache/kafka/blob/trunk/LICENSE | summarise | robots OK | confirmed |
| Apache Airflow | https://airflow.apache.org/docs/ | Apache-2.0 | https://github.com/apache/airflow/blob/main/LICENSE | summarise | robots OK | confirmed |
| Apache Spark | https://spark.apache.org/docs/latest/ | Apache-2.0 | https://github.com/apache/spark/blob/master/LICENSE | summarise | robots OK | confirmed |
| PostgreSQL | https://www.postgresql.org/docs/current/ | PostgreSQL License (covers documentation) | https://www.postgresql.org/docs/current/legalnotice.html | summarise | robots OK | confirmed |
| MongoDB | https://www.mongodb.com/docs/manual/ | CC-BY-NC-SA-3.0-US | https://www.mongodb.com/docs/manual/about/ | link only (NC·SA) | **Terms forbid robots** | confirmed |
| Redis | https://redis.io/docs/latest/ | CC-BY-NC-SA-4.0 (some parts CC-BY-SA-4.0) | https://github.com/redis/docs/blob/main/LICENSE | link only (NC·SA) | **Terms forbid robots** (robots.txt allows) | confirmed |
| Elasticsearch | https://www.elastic.co/docs/ | CC-BY-NC-ND-4.0 | https://github.com/elastic/docs-content/blob/main/LICENSE | link only (NC·ND); prefer OpenSearch docs | **Terms forbid robots and "deep-link"** | confirmed |
| Node.js | https://nodejs.org/api/ | MIT | https://github.com/nodejs/node/blob/main/LICENSE | summarise | robots OK | confirmed |
| Express | https://expressjs.com/ | CC-BY-4.0 | https://github.com/expressjs/expressjs.com/blob/main/LICENSE.md | summarise (출처 표기) | robots OK | confirmed |
| NestJS | https://docs.nestjs.com/ | MIT | https://github.com/nestjs/docs.nestjs.com/blob/master/LICENSE | summarise | robots OK | confirmed |
| FastAPI | https://fastapi.tiangolo.com/ | MIT | https://github.com/fastapi/fastapi/blob/master/LICENSE | summarise | robots OK | confirmed |
| Python | https://docs.python.org/3/ | PSF-2.0 / examples also 0BSD | https://docs.python.org/3/license.html | summarise | robots OK for `/3/` | confirmed |
| pandas | https://pandas.pydata.org/docs/ | BSD-3-Clause | https://github.com/pandas-dev/pandas/blob/main/LICENSE | summarise | robots OK | confirmed |
| scikit-learn | https://scikit-learn.org/stable/ | BSD-3-Clause | https://github.com/scikit-learn/scikit-learn/blob/main/COPYING | summarise | robots.txt not found | confirmed |
| PyTorch | https://docs.pytorch.org/docs/stable/ | BSD-3-Clause style | https://github.com/pytorch/pytorch/blob/main/LICENSE | summarise | robots OK | confirmed |
| Hugging Face (Transformers, Hub) | https://huggingface.co/docs | Apache-2.0 (per library repo) | https://github.com/huggingface/transformers/blob/main/LICENSE | summarise; check the repo for other libraries | robots OK; no clause found | confirmed for these two |
| OpenAI docs | https://developers.openai.com/api/docs | none found | https://openai.com/policies/terms-of-use/ | link only | Terms bar programmatic extraction from "Services"; reach over docs unclear | **unconfirmed** |
| Anthropic docs | https://platform.claude.com/docs/ | none found | https://www.anthropic.com/legal/commercial-terms | link only | Consumer terms bar crawling and bots; reach over docs unclear; robots OK | **unconfirmed** |
| Google Gemini docs | https://aistudio.google.com/docs | CC-BY-4.0 / code Apache-2.0 | https://aistudio.google.com/docs/documentation-policy.md | summarise (출처 표기) | robots OK; Google terms require following robots.txt | confirmed |
| Model Context Protocol | https://modelcontextprotocol.io/docs/ | docs CC-BY-4.0 / spec Apache-2.0 (older parts MIT) | https://github.com/modelcontextprotocol/modelcontextprotocol/blob/main/LICENSE | summarise (출처 표기) | robots OK | confirmed |
| LangChain | https://docs.langchain.com/ | MIT | https://github.com/langchain-ai/docs/blob/main/LICENSE | summarise | robots OK | confirmed |
| Spring AI | https://docs.spring.io/spring-ai/reference/ | Apache-2.0 | https://github.com/spring-projects/spring-ai/blob/main/LICENSE | summarise | robots OK, crawl-delay 1; Broadcom terms unread | confirmed |
| Spring Data Redis | https://docs.spring.io/spring-data/redis/reference/ | Apache-2.0 + free-copy notice | https://github.com/spring-projects/spring-data-redis/blob/main/LICENSE.txt | summarise | same as Spring AI | confirmed |
| Spring for Apache Kafka | https://docs.spring.io/spring-kafka/reference/ | Apache-2.0 | https://github.com/spring-projects/spring-kafka/blob/main/LICENSE | summarise | same as Spring AI | confirmed |
| Spring Batch | https://docs.spring.io/spring-batch/reference/ | Apache-2.0 | https://github.com/spring-projects/spring-batch/blob/main/LICENSE | summarise | same as Spring AI | confirmed |
| QueryDSL | https://openfeign.github.io/querydsl/ (original: http://querydsl.com/) | Apache-2.0 | https://github.com/OpenFeign/querydsl/blob/master/LICENSE.txt | summarise | robots.txt not readable (querydsl.com) | confirmed |
| Next.js | https://nextjs.org/docs | MIT | https://github.com/vercel/next.js/blob/canary/license.md | summarise | robots.txt not found | confirmed |
| TanStack Query | https://tanstack.com/query/latest | MIT (repo) but restrictive site terms | https://github.com/TanStack/query/blob/main/LICENSE | summarise from the GitHub docs folder | robots OK; no clause found | confirmed, sources conflict |
| Redux Toolkit | https://redux-toolkit.js.org/ (now redirects to https://redux.js.org/toolkit/) | MIT | https://github.com/reduxjs/redux-toolkit/blob/master/LICENSE | summarise | robots.txt not found | confirmed |
| Tailwind CSS | https://tailwindcss.com/docs | Proprietary (docs not open source) | https://github.com/tailwindlabs/tailwindcss.com/blob/main/README.md | link only | robots.txt not found | confirmed |
| Playwright | https://playwright.dev/docs/intro | CC-BY-4.0 (site repo) / Apache-2.0 (main repo) | https://github.com/microsoft/playwright.dev/blob/main/LICENSE | summarise (출처 표기) | robots OK | confirmed |
| Vitest | https://vitest.dev/guide/ | MIT | https://github.com/vitest-dev/vitest/blob/main/LICENSE | summarise | robots OK | confirmed |
| Testing Library | https://testing-library.com/docs/ | MIT | https://github.com/testing-library/testing-library-docs/blob/main/LICENSE | summarise | robots OK | confirmed |
| Storybook | https://storybook.js.org/docs | MIT | https://github.com/storybookjs/storybook/blob/next/LICENSE | summarise | robots OK | confirmed |
| web.dev | https://web.dev/ | CC-BY-4.0 / code Apache-2.0 | https://developers.google.com/terms/site-policies | summarise (출처 표기) | robots OK; follow robots.txt | confirmed |
| W3C / WCAG | https://www.w3.org/TR/WCAG22/ | W3C Document License 2023 (no derivatives) | https://www.w3.org/copyright/document-license-2023/ | short quote (수정 없는 인용 + 링크·저작권 고지) | robots OK | confirmed |
| OWASP Top 10 | https://owasp.org/Top10/ | CC-BY-SA-4.0 | https://github.com/OWASP/Top10/blob/master/LICENSE | short quote (직접 작성, 각색 금지) | robots OK | confirmed |
| OWASP Cheat Sheet Series | https://cheatsheetseries.owasp.org/ | CC-BY-SA-4.0 | https://github.com/OWASP/CheatSheetSeries/blob/master/LICENSE.md | short quote (직접 작성, 각색 금지) | robots OK | confirmed |
| OWASP LLM Top 10 (2026) | https://genai.owasp.org/llm-top-10/ | CC-BY-SA-4.0 | https://genai.owasp.org/llm-top-10/ | short quote (직접 작성, 각색 금지) | robots OK | confirmed |
| NIST publications | https://csrc.nist.gov/pubs | No US copyright; free reuse with citation | https://www.nist.gov/open/copyright-fair-use-and-licensing-statements-srd-data-software-and-technical-series-publications | summarise (권장 인용 표기) | robots OK, crawl-delay 10 | confirmed |
| KISA 소프트웨어 개발 보안 가이드 | https://www.kisa.or.kr/2060204/form?postSeq=5 | 공공누리 출처표시 | https://www.kisa.or.kr/2060204/form?postSeq=5&lang_type=KO&page=1 | summarise (출처 표기) | not found (robots.txt error) | confirmed |
| KISA other guides | https://www.kisa.or.kr/2060204 | per document; none shown on 진단가이드 2021 | — | link only until each mark is checked | not found | **unconfirmed** |
| Android Developers | https://developer.android.com/ | docs Apache-2.0 / other CC-BY-2.5 | https://developer.android.com/license | summarise | robots OK; follow robots.txt | confirmed |
| Apple developer docs | https://developer.apple.com/documentation/ | Proprietary (All rights reserved) | https://www.apple.com/legal/internet-services/terms/site.html | link only | **Terms forbid robots/monitoring** | confirmed (general site terms; Developer Agreement text not read) |
| Flutter | https://docs.flutter.dev/ | CC-BY-4.0 / code BSD-3-Clause | https://docs.flutter.dev/ (footer) | summarise (출처 표기) | robots OK | confirmed |
| Kotlin | https://kotlinlang.org/docs/ | Apache-2.0 | https://kotlinlang.org/docs/contribute.html | summarise | robots OK; JetBrains terms bar robots, reach unclear | confirmed |
| ISTQB Glossary | https://glossary.istqb.org/ | CC-BY-4.0 | https://glossary.istqb.org/en_US/search (footer) | summarise (출처 표기) | not found | confirmed (glossary only) |
| Martin Fowler | https://martinfowler.com/ | © Martin Fowler; no republishing | https://martinfowler.com/faq.html | link only | robots OK | confirmed |
| Microsoft Learn (azure-docs, learn, dotnet) | https://learn.microsoft.com/ | CC-BY-4.0 per repository | https://github.com/MicrosoftDocs/azure-docs/blob/main/LICENSE | summarise only if the page's repo licence is checked | robots OK; no clause found | confirmed for the named repos |
| Azure Architecture Center | https://learn.microsoft.com/en-us/azure/architecture/ | default Learn terms (personal, non-commercial); repo 404 | https://learn.microsoft.com/en-us/legal/termsofuse | link only | robots OK; no clause found | **unconfirmed** |
| Google SRE book | https://sre.google/sre-book/table-of-contents/ | CC-BY-NC-ND-4.0 | https://sre.google/sre-book/table-of-contents/ (footer) | link only (NC·ND) | robots OK | confirmed |
| 12factor.net | https://12factor.net/ | MIT (original) / CC-BY-4.0 (new edition) | https://github.com/heroku/12factor/blob/main/LICENSE | summarise | robots.txt not found | confirmed |
| OSTEP | https://pages.cs.wisc.edu/~remzi/OSTEP/ | none found (free to read) | https://pages.cs.wisc.edu/~remzi/OSTEP/ | link only | robots.txt not found | **unconfirmed** |
| Dive into Systems | https://diveintosystems.org/book/ | CC-BY-NC-ND-4.0 | https://diveintosystems.org/book/ (footer) | link only (NC·ND) | not checked | confirmed |
| Algorithms (Erickson) | https://jeffe.cs.illinois.edu/teaching/algorithms/ | CC-BY-4.0 (book only) | https://jeffe.cs.illinois.edu/teaching/algorithms/ | summarise (출처 표기) | not checked | confirmed |
| OpenDSA | https://opendsa-server.cs.vt.edu/ | MIT | https://github.com/OpenDSA/OpenDSA/blob/master/MIT-license.txt | summarise | robots OK | confirmed |
| Computer Networks: A Systems Approach | https://book.systemsapproach.org/ | CC-BY-4.0 | https://github.com/SystemsApproach/book/blob/master/LICENSE | summarise (출처 표기) | not checked | confirmed |
| MIT OCW | https://ocw.mit.edu/ | CC-BY-NC-SA-4.0 | https://ocw.mit.edu/pages/privacy-and-terms-of-use/ | link only (NC·SA) | robots OK; no clause found | confirmed |
| OpenStax Intro to CS | https://openstax.org/books/introduction-computer-science/ | CC-BY-NC-SA + no LLM ingestion | https://openstax.org/books/introduction-computer-science/pages/1-introduction | do not use (AI 입력 금지) | robots OK, but no LLM ingestion | confirmed |
| Refactoring.Guru | https://refactoring.guru/ | Proprietary with citation permission | https://refactoring.guru/content-usage-policy | short quote (해당 페이지 링크 필수) | not checked | confirmed |
| OpenSearch docs (Elastic substitute) | https://docs.opensearch.org/ | Apache-2.0 | https://github.com/opensearch-project/documentation-website/blob/main/LICENSE | summarise | not checked | confirmed |
| Swift book (iOS substitute) | https://docs.swift.org/swift-book/ | Apache-2.0 | https://github.com/swiftlang/swift-book/blob/main/LICENSE.txt | summarise | not checked | confirmed |
