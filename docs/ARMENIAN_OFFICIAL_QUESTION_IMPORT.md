# ARM DRIVE AI — Armenian official question import rules

## Scope
Armenian-language official question PDFs only. Do not import or translate Russian, English, Arabic, or Persian content in this phase.

## Source of truth
Use the official RA Ministry of Internal Affairs / Road Police exam-question page:
https://roadpolice.am/hy/viv-exam

Import each category group separately:
- A/B/C: groups 1–10
- D/T: groups 1–10

## Correct-answer extraction
The official PDF's answer key / lower-page answer annotation is authoritative. In particular, when the PDF labels an answer with the Armenian wording «Ճիշտ պատասխան», capture the option indicated there.

Rules:
1. Never infer the correct option from general traffic-law knowledge or from the apparent image.
2. Preserve the exact displayed option text and its original order.
3. Store the correct option as a zero-based `correctOptionIndex`, and also retain the literal answer-key text and page reference in `answerKey`.
4. If the key is missing, unclear, or conflicts with the question page, mark the question `verificationStatus: "needs_review"`; do not guess.
5. Record the PDF URL, group, question number, and page number for traceability.

## Suggested question record
```json
{
  "id": "abc-g1-q001",
  "text": "Exact Armenian question text",
  "options": ["Exact option 1", "Exact option 2"],
  "correctOptionIndex": 0,
  "answerKey": {
    "label": "Ճիշտ պատասխան",
    "literalValue": "1",
    "pdfPage": 1,
    "verificationStatus": "verified"
  },
  "visual": {
    "required": true,
    "asset": "exam/abc/group-1/q001.png",
    "status": "extracted_from_official_pdf"
  },
  "animation": {
    "type": "scenario_specific",
    "status": "pending"
  }
}
```

## Images and animations
- Extract and preserve each official question diagram as its own image asset.
- Link the image to the matching question ID; do not substitute a generic road diagram.
- Create an animation only after the diagram, road signs, lane layout, vehicle positions, and official correct answer have been checked.
- Correct selection: animate the lawful/safe sequence.
- Incorrect selection: animate the unsafe consequence only where the depicted situation supports it, then show the correct sequence and a short Armenian explanation.
- Do not depict a collision if the official scenario does not support that outcome.

## Completion status
A group is complete only when every question, every option, the answer key, and every required diagram have been imported and checked. Keep separate counts for total questions, verified answers, and extracted images. Partial imports must remain explicitly marked partial.
