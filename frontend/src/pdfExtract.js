// Reads the student's details from the text of a UEW certificate PDF (first page).
// pdf.js is loaded only when a file is chosen, so it does not slow down the rest of the app.

const clean = (text) => text.replace(/\s+/g, ' ')
  .replace(/\(\s+/g, '(')
  .replace(/\s+\)/g, ')')
  .replace(/\bTec\s*hnology\b/g, 'Technology')
  .trim();

export async function extractCertificateDetails(file) {
  const pdfjs = await import('pdfjs-dist');
  const { default: workerUrl } = await import('pdfjs-dist/build/pdf.worker.min.mjs?url');
  pdfjs.GlobalWorkerOptions.workerSrc = workerUrl;

  const pdf = await pdfjs.getDocument({ data: await file.arrayBuffer() }).promise;
  const page = await pdf.getPage(1);
  const content = await page.getTextContent();
  const text = content.items.map((item) => item.str || '').join(' ');

  const name = text.match(/certify\s+that\s+([\w\s]+?)\s+having\s+pursued/i);
  const programme = text.match(/to\s+the\s+degree\s+of\s+(Bachelor\s+of\s+(?:Arts|Science))/i)
    || text.match(/(Bachelor\s+of\s+(?:Arts|Science))/i);
  const graduateClass = text.match(/with\s+((?:FIRST|SECOND|THIRD)\s+CLASS\s+HONOURS(?:\s*\([^)]+\))?|PASS)/i);
  const department = text.match(/in\s+([A-Za-z\s]+?Education)/i);

  return {
    studentName: name ? clean(name[1]) : null,
    programme: programme ? clean(programme[1]) : null,
    graduateClass: graduateClass ? clean(graduateClass[1]) : null,
    department: department ? clean(department[1]) : null,
  };
}
