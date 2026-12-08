import styles from '../../styles/view.module.css';
import SidePanel from './SidePanel';
import ViewHeader from './ViewHeader';
import AttachmentPreview from './Sections/Attachments/AttachmentPreview';

import GenericContent from './PageJSON/Rendering/GenericContent';
import { resolvePageJson } from './PageJSON/MasterJSON';

import sequenceOntology from '../../namespace/sequence-ontology';
import systemsBiologyOntology from '../../namespace/systems-biology-ontology';
import edamOntology from '../../namespace/edam-ontology';

import { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import { faBars } from '@fortawesome/free-solid-svg-icons';
import getOwner from '../../sparql/getOwner';
import getQueryResponse from '../../sparql/tools/getQueryResponse';

export default function Shell(properties) {
  const [translation, setTranslation] = useState(0);
  const [isOwner, setIsOwner] = useState(false);
  const [ownerChecked, setOwnerChecked] = useState(false);
  const dispatch = useDispatch();
  const loggedIn = useSelector(state => state.user.loggedIn);
  const token = useSelector(state => state.user.token);
  const username = useSelector(state => state.user.username);
  const graphUri = useSelector(state => state.user.graphUri);
  const plugins = properties.plugins;
  const metadata = properties.metadata;

  useEffect(() => {
    let active = true;
    setIsOwner(false);
    setOwnerChecked(false);

    if (!properties.uri || !loggedIn || !token || (!graphUri && !username)) {
      setOwnerChecked(true);
      return;
    }

    const targetUri = properties.uri.endsWith('/share')
      ? properties.uri.split('/').slice(0, -2).join('/')
      : properties.uri;

    getQueryResponse(dispatch, getOwner, { uri: targetUri }, token)
      .then(owners => {
        if (!active) return;
        const owned = (owners || []).some(
          res =>
            res.ownedBy &&
            ((graphUri && res.ownedBy === graphUri) ||
              (username && res.ownedBy.endsWith(`/user/${username}`)))
        );
        setIsOwner(owned);
        setOwnerChecked(true);
      })
      .catch(() => {
        if (!active) return;
        setIsOwner(false);
        setOwnerChecked(true);
      });

    return () => {
      active = false;
    };
  }, [dispatch, properties.uri, loggedIn, token, username, graphUri]);

  const json = resolvePageJson(metadata?.types);

  if (metadata && !metadata.displayId) {
    metadata.displayId = displayIdFromUri(properties.uri);
  }
  if (metadata && !metadata.name && metadata.displayId)
    metadata.name = metadata.displayId;

  let getSearchData = getSearch(formatMultipleTitles(metadata.types)[0]);
  metadata.search = getSearchData;

  const headerUri = metadata.version
    ? `${metadata.persistentIdentity}/${metadata.version}`
    : (metadata.persistentIdentity || properties.uri);

  return (
    <>
      <div
        className={styles.panelbutton}
        role="button"
        onClick={() => {
          translation == 18 ? setTranslation(0) : setTranslation(18);
        }}
      >
        <FontAwesomeIcon icon={faBars} size="1x" />
      </div>
      <div className={styles.container}>
        <SidePanel
          metadata={metadata}
          type={properties.type}
          uri={properties.uri}
          json={json}
          plugins={plugins}
          isOwner={isOwner}
          translation={translation}
          setTranslation={setTranslation}
        />
        <div className={styles.content}>
        <ViewHeader
          name={metadata.name}
          displayId={metadata.displayId}
          description={metadata.description}
          type={metadata.types}
          uri={headerUri}
          search={metadata.search}
          isOwner={isOwner}
        />
        <div className={styles.sections}>
          {json?.type === 'http://sbols.org/v2#Attachment' && (
            <AttachmentPreview
              key={properties.uri}
              uri={properties.uri}
              name={metadata.name}
              translation={translation}
            />
          )}
          <GenericContent json={json} uri={properties.uri} metadata={false} plugins={plugins} type={properties.type} translation={translation} isOwner={isOwner} ownerChecked={ownerChecked} />
        </div>
      </div>
      <div></div>
    </div>
    </>
  );
}

export function displayIdFromUri(uri) {
  if (!uri || typeof uri !== 'string') return '';
  try {
    const path = new URL(uri).pathname.replace(/\/+$/, '');
    const parts = path.split('/').filter(Boolean);
    if (parts.length === 0) return '';
    const last = parts[parts.length - 1];
    if (/^\d/.test(last) && parts.length >= 2) return parts[parts.length - 2];
    return last;
  } catch {
    const parts = uri.split('/').filter(Boolean);
    if (parts.length === 0) return '';
    const last = parts[parts.length - 1];
    if (/^\d/.test(last) && parts.length >= 2) return parts[parts.length - 2];
    return last;
  }
}

function formatTitle(title) {
  let link;
  const parts = title.split('/');
  if (parts.length >= 2 && title.startsWith('http')) {
    const lastPart = parts[parts.length - 1];
    link = title;
    if (/^1(\.0+)*$/.test(lastPart)) {
      title = parts[parts.length - 2];
    } else {
      const delimiters = ['#', '%', '/'];
      const lastPartSegments = lastPart.split(new RegExp(`[${delimiters.join('')}]`));

      title = lastPartSegments.pop();
    }
  }
  if (/SO:\s*(\d{7})/.test(title)) {
    for (let key in sequenceOntology) {
      if (title === key) {
        title = sequenceOntology[key].name;
        break;
      }
    }
  }
  if (/SBO:\s*(\d{7})/.test(title)) {
    for (let key in systemsBiologyOntology) {
      if (title === key) {
        title = systemsBiologyOntology[key].name;
        break;
      }
    }
  }
  if (/http:\/\/edamontology\.org\/format_\d{4}/.test(title)) {
    for (let key in edamOntology) {
      if (title === key) {
        title = edamOntology[key];
      }
    }
  }

  return [title, link];
}

export function formatMultipleTitles(titles) {
  // Split the titles string into an array of individual titles
  const titleArray = titles.split(',');

  // Process each title independently and also collect their links
  const processedTitles = titleArray.map((singleTitle) => {
    const [formattedTitle, link] = formatTitle(singleTitle.trim());
    return { title: formattedTitle, link };
  });

  // Join the processed titles back into a single string, separated by commas
  const formattedTitlesString = processedTitles.map(item => item.title).join(", ");
  const linksArray = processedTitles.map(item => item.link);

  // If you need to do something with linksArray, you can use it here

  return [formattedTitlesString, linksArray];
}


function getSearch(type) {
  // list the top levels
  const toplevel = ["Activity", "Agent", "Association", "Attachment", "CombinatorialDerivation", "Datasheet", "Experiment", "FunctionalComponent", "Implementation", "Model", "ModuleDefinition", "Plan", "Sequence", "Usage"]
  //return true,false based on type
  if (type === "ComponentDefinition") {
    return {
      twins: true,
      similar: true,
      uses: true
    };
  }
  //if top level
  if (toplevel.includes(type)) {
    return {
      twins: false,
      similar: false,
      uses: true
    };
  }
  else {
    return {
      twins: false,
      similar: false,
      uses: false
    };
  }
}

export function isValidURI(uri) {
  const pattern = /^(https?|ftp|file):\/\/([A-Za-z0-9.-]+)(:[0-9]+)?(\/[A-Za-z0-9._:-]+)*(\/)?(\?[^\s#]*)?(#[^\s]*)?$/i;
  return pattern.test(uri);
}
