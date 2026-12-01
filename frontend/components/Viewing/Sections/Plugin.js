import axios from 'axios';
import { useEffect, useState } from 'react';
import parse, { domToReact } from 'html-react-parser';
import getConfig from 'next/config';
const { publicRuntimeConfig } = getConfig();
import { useSelector, useDispatch } from 'react-redux';

import Section from './Section';
import { showPluginSection, hidePluginSection } from '../../../redux/actions';

export default function Plugin(properties) {

  const [status, setStatus] = useState(null);
  const [content, setContent] = useState('<div>Loading Data From Plugin...</div>');
  const pageSectionsOrder = useSelector(state => state.pageSections.order);
  const dispatch = useDispatch();
  const theme = JSON.parse(localStorage.getItem('theme')) || {};
  const token = useSelector(state => state.user.token);
  
  const pluginsUseLocalCompose = (theme && theme.pluginsUseLocalCompose) 
    ? theme.pluginsUseLocalCompose 
    : false;
    
  const pluginLocalComposePrefix = (theme && theme.pluginLocalComposePrefix) 
    ? theme.pluginLocalComposePrefix 
    : null;

  let uri = properties.uri;

  let type;

  switch(properties.type) {
    case 'Component':
      type = 'ComponentInstance'
      break
    case 'Module':
      type = 'ModuleInstance'
      break
    case 'ComponentDefinition':
      type = 'Component'
      break
    case 'ModuleDefinition':
      type = 'Module'
      break
    default:
      type = properties.type
  }

  

  useEffect(() => {
      setContent('<div>Loading Data From Plugin...</div>');
      evaluatePlugin(properties.plugin, properties.type, pluginsUseLocalCompose, pluginLocalComposePrefix, token).then(responseStatus => {
        setStatus(responseStatus)

        if(responseStatus) {
          dispatch(showPluginSection(properties.plugin.name)); // To unhide
          const downloadContent = async () => {
            const publicPrefix = theme.uriPrefix + 'public/';
            if(!uri.includes(publicPrefix)) {
              const shareLink = await getShareLink(uri.split(theme.uriPrefix).join(''));
              uri = shareLink;
              //Replace backend with uriPrefix
              uri = uri.replace(publicRuntimeConfig.backend, theme.uriPrefix);
            }

            let uriSuffix = uri.split(theme.uriPrefix).join('');
            //Remove first slash if it exists
            if (uriSuffix.startsWith('/')) {
              uriSuffix = uriSuffix.slice(1);
            }

            const pluginData = {
              uriSuffix: uriSuffix,
              instanceUrl: pluginsUseLocalCompose ? pluginLocalComposePrefix : `${publicRuntimeConfig.backend}/`,
              size: 1,
              type: type,
              top: properties.uri,
              token: localStorage.getItem('userToken')
            };

            const renderResponse = await runPlugin(properties.plugin, pluginData, pluginsUseLocalCompose, pluginLocalComposePrefix, token);
            setContent(renderResponse.data);
            setStatus(renderResponse.status === 200);
            };
          downloadContent();

        }
        else {
          setStatus(false); 
        }


    }).catch(error => {
      setStatus(false);
  });
      
  }, [pageSectionsOrder]);

  useEffect(() => {
    if (status === false) {
      dispatch(hidePluginSection(properties.plugin.name));
    }
  }, [status]);

  if (status) {

    return (
      <Section title={properties.title} pluginID={properties.pluginID} >
        <div id={properties.plugin.name}>
          {parse(`${content}`, getOptions(properties.plugin.name, theme))}
        </div>
      </Section>
      
    );
  }
  
  else {
    
    return null
  }
  
}


async function evaluatePlugin(plugin, type, pluginsUseLocalCompose, pluginLocalComposePrefix, token) {

  switch(type) {
    case 'Component':
      type = 'ComponentInstance'
      break
    case 'Module':
      type = 'ModuleInstance'
      break
    case 'ComponentDefinition':
      type = 'Component'
      break
    case 'ModuleDefinition':
      type = 'Module'
      break
  }
  return await axios({
    method: 'POST',
    url: `${publicRuntimeConfig.backend}/callPlugin`,
    headers: {
      'X-authorization': token
    },
    data: {
      name: plugin.name,
      endpoint: 'evaluate',
      category: 'rendering',
      data: {
        type: type
      }
    }
  }).then(response => {
    return response.status === 200;
  }).catch(error => {
    return false
  });
}

async function getShareLink(uriSuffix) {
  const token = localStorage.getItem('userToken');
  return await axios({
    method: 'GET',
    url: `${publicRuntimeConfig.backend}/${uriSuffix}/shareLink`,
    user: token, // Assuming the API requires a user token for authentication
    headers: {
      'Accept': 'text/plain',
      'X-authorization': token
    }
  }).then(response => {
    return response.data;
  }
  ).catch(error => {
    return error;
  });
}

async function runPlugin(plugin, pluginData, pluginsUseLocalCompose, pluginLocalComposePrefix, token) {
  return await axios({
    method: 'POST',
    url: `${publicRuntimeConfig.backend}/callPlugin`,
    data: {
      name: plugin.name,
      endpoint: 'run',
      data: pluginData,
      category: 'rendering',
      prefix: pluginsUseLocalCompose ? pluginLocalComposePrefix : null
    },
    headers: {
      'X-authorization': token
    }
  }).then(response => {
    return response;
  }).catch(error => {
    return error;
  })
  
}
const acceptedTags = ['h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'a', 'img', 'ul', 'ol', 'li', 'table', 'tr', 'td', 'th', 'thead', 'tbody', 'tfoot', 'caption', 'div', 'span', 'br', 'hr', 'pre', 'code', 'blockquote', 'strong', 'em', 'i', 'b', 'u', 's', 'sub', 'sup', 'del', 'ins', 'mark', 'small', 'big', 'abbr', 'cite', 'dfn', 'kbd', 'q', 'samp', 'var', 'time', 'address', 'article', 'aside', 'footer', 'header', 'nav', 'section', 'main', 'figure', 'figcaption', 'details', 'summary', 'dialog', 'menu', 'menuitem', 'menuitem', 'meter', 'progress', 'output', 'canvas', 'audio', 'video', 'iframe', 'object', 'embed', 'param', 'source', 'track', 'map', 'area', 'form', 'label', 'input', 'button', 'select', 'datalist', 'optgroup', 'option', 'textarea', 'fieldset', 'legend', 'datalist', 'output', 'progress', 'meter', 'details', 'summary', 'command', 'menu', 'menuitem', 'menuitem', 'script', 'noscript', 'style', 'link', 'meta', 'title', 'base', 'head', 'body', 'html', 'br', 'hr', 'wbr', 'img', 'area', 'map', 'track', 'source', 'param', 'iframe', 'embed', 'object', 'canvas', 'script', 'noscript', 'style', 'link', 'meta', 'title', 'base', 'head', 'body', 'html', 'br', 'hr', 'wbr', 'img', 'area', 'map', 'track', 'source', 'param', 'iframe', 'embed', 'object', 'canvas', 'script', 'noscript', 'style', 'link', 'meta', 'title', 'base', 'head', 'body', 'html', 'br', 'hr', 'wbr', 'img', 'area', ];

function rewritePluginHref(href, theme) {
  if (!href || typeof href !== 'string') {
    return href;
  }
  const prefixes = [
    publicRuntimeConfig.backend,
    theme && theme.uriPrefix,
    theme && theme.instanceUrl
  ].filter(Boolean);

  for (const prefix of prefixes) {
    const normalized = prefix.replace(/\/+$/, '');
    if (normalized && href.startsWith(normalized + '/')) {
      return href.slice(normalized.length);
    }
  }
  return href;
}

const getOptions = (pluginName, theme) => {
  const options = {
    replace: domNode => {
      if (!domNode.attribs) {
        return;
      }

      if (domNode.name === '!doctype html') {
        return <></>;
      }

      if (!acceptedTags.includes(domNode.name)) {
        return <>{domToReact(domNode.children, options)}</>;
      }

      if (domNode.name === 'html' || domNode.name === 'head' || domNode.name === 'body') {
        return <>{domToReact(domNode.children, options)}</>;
      }

      if (domNode.name === 'a' && domNode.attribs.href) {
        const rewrittenHref = rewritePluginHref(domNode.attribs.href, theme);
        if (rewrittenHref !== domNode.attribs.href) {
          domNode.attribs.href = rewrittenHref;
        }
      }

      if (domNode.type === 'script' && pluginName) {
        const script = document.createElement('script');
        if (domNode.attribs.src) {
          script.src = domNode.attribs.src;
        }
        script.type = 'text/javascript';
        script.innerText = `${domToReact(domNode.children, options)}`;
        const container = document.getElementById(pluginName);
        if (container) {
          container.appendChild(script);
        }
        return <></>;
      }
    }
  };

  return options;
};
